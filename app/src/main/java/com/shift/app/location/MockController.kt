package com.shift.app.location

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.shift.app.data.GeoPoint
import com.shift.app.data.MoveMode
import com.shift.app.data.RoutePlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class MockStatus {
    NOT_CONFIGURED, READY, STARTING, ACTIVE, PAUSED, STOPPING, ERROR
}

data class LocationSnapshot(
    val point: GeoPoint,
    val accuracy: Float,
    val speedMs: Float,
    val bearing: Float,
    val timestampMs: Long
)

data class MockState(
    val status: MockStatus = MockStatus.NOT_CONFIGURED,
    val message: String? = null,
    val target: GeoPoint? = null,
    val targetName: String? = null,
    val route: RoutePlan? = null,
    val movementMode: MoveMode? = null,
    val current: LocationSnapshot? = null,
    val progress: Float = 0f,
    val currentSpeedMs: Float = 0f,
    val elapsedMs: Long = 0,
    val remainingMs: Long = 0,
    val updatesSent: Long = 0,
    val lastUpdateMs: Long = 0,
    val startedAtMs: Long = 0
) {
    val isRunning: Boolean get() = status == MockStatus.ACTIVE || status == MockStatus.PAUSED
    val isTransitioning: Boolean get() = status == MockStatus.STARTING || status == MockStatus.STOPPING
    val isMoving: Boolean get() = isRunning && route != null
}

/**
 * Single source of truth for the mock-location state machine. The UI talks to this
 * object; the foreground service drives the active states.
 */
object MockController {
    private val _state = MutableStateFlow(MockState())
    val state: StateFlow<MockState> = _state.asStateFlow()

    @Volatile
    var serviceRunning: Boolean = false
        internal set

    // Plan handed from the UI to the service.
    @Volatile var pendingTarget: GeoPoint? = null
    @Volatile var pendingName: String? = null
    @Volatile var pendingRoute: RoutePlan? = null
    @Volatile var pendingMode: MoveMode? = null
    @Volatile var pendingSpeedMs: Float = 0f
    @Volatile var pendingDurationS: Double? = null
    @Volatile var updateIntervalMs: Long = 1000L
    @Volatile var accuracyM: Float = 5f
    @Volatile var detailedNotification: Boolean = true

    /** True when SHIFT is the app selected in Developer options > Select mock location app. */
    fun isConfigured(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_MOCK_LOCATION,
                android.os.Process.myUid(),
                context.packageName
            )
            if (mode == AppOpsManager.MODE_DEFAULT) {
                // Some older devices store the selection in the secure setting only.
                val secure = android.provider.Settings.Secure.getString(
                    context.contentResolver, "mock_location"
                )
                secure == "1"
            } else {
                mode == AppOpsManager.MODE_ALLOWED
            }
        } catch (e: Exception) {
            false
        }
    }

    fun setTarget(point: GeoPoint?, name: String?) {
        _state.update { it.copy(target = point, targetName = name) }
    }

    fun applySettings(updateIntervalMs: Long, accuracyM: Float, detailedNotification: Boolean) {
        this.updateIntervalMs = updateIntervalMs.coerceIn(250L, 10000L)
        this.accuracyM = accuracyM.coerceIn(1f, 100f)
        this.detailedNotification = detailedNotification
    }

    /** Re-reads the mock-app configuration. Safe to call often. */
    fun refresh(context: Context) {
        if (serviceRunning) return
        val configured = isConfigured(context)
        _state.update { s ->
            when {
                !configured -> s.copy(status = MockStatus.NOT_CONFIGURED)
                s.status == MockStatus.NOT_CONFIGURED -> s.copy(status = MockStatus.READY)
                else -> s
            }
        }
    }

    fun start(
        context: Context,
        target: GeoPoint,
        name: String?,
        route: RoutePlan?,
        mode: MoveMode?,
        speedMs: Float,
        durationS: Double?
    ) {
        if (serviceRunning || _state.value.isTransitioning) return
        if (!isConfigured(context)) {
            _state.update {
                it.copy(
                    status = MockStatus.NOT_CONFIGURED,
                    target = target,
                    targetName = name,
                    message = "SHIFT is not the selected mock location app. Open setup to select it."
                )
            }
            return
        }
        pendingTarget = target
        pendingName = name
        pendingRoute = route
        pendingMode = mode
        pendingSpeedMs = speedMs
        pendingDurationS = durationS
        _state.update {
            it.copy(
                status = MockStatus.STARTING,
                message = null,
                target = target,
                targetName = name,
                route = route,
                movementMode = mode,
                current = null,
                progress = 0f,
                currentSpeedMs = 0f,
                elapsedMs = 0,
                remainingMs = 0,
                updatesSent = 0
            )
        }
        val intent = Intent(context, MockLocationService::class.java).setAction(MockLocationService.ACTION_START)
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (e: Exception) {
            _state.update {
                it.copy(status = MockStatus.ERROR, message = "Could not start the background service: ${e.message}")
            }
        }
    }

    fun stop(context: Context) {
        if (!serviceRunning) {
            _state.update { it.copy(status = if (isConfigured(context)) MockStatus.READY else MockStatus.NOT_CONFIGURED) }
            return
        }
        _state.update { it.copy(status = MockStatus.STOPPING) }
        try {
            context.startService(Intent(context, MockLocationService::class.java).setAction(MockLocationService.ACTION_STOP))
        } catch (e: Exception) {
            _state.update { it.copy(status = MockStatus.ERROR, message = "Could not stop the service: ${e.message}") }
        }
    }

    fun pause(context: Context) {
        if (!serviceRunning) return
        try {
            context.startService(Intent(context, MockLocationService::class.java).setAction(MockLocationService.ACTION_PAUSE))
        } catch (_: Exception) {
        }
    }

    fun resume(context: Context) {
        if (!serviceRunning) return
        try {
            context.startService(Intent(context, MockLocationService::class.java).setAction(MockLocationService.ACTION_RESUME))
        } catch (_: Exception) {
        }
    }

    // ---- Service callbacks ----

    internal fun onServiceActive(snapshot: LocationSnapshot, mode: MoveMode?, route: RoutePlan?) {
        serviceRunning = true
        _state.update {
            it.copy(
                status = MockStatus.ACTIVE,
                message = null,
                current = snapshot,
                movementMode = mode,
                route = route,
                startedAtMs = System.currentTimeMillis(),
                lastUpdateMs = snapshot.timestampMs,
                updatesSent = 1,
                progress = 0f
            )
        }
    }

    internal fun onTick(
        snapshot: LocationSnapshot,
        progress: Float,
        speedMs: Float,
        elapsedMs: Long,
        remainingMs: Long,
        updatesSent: Long
    ) {
        _state.update {
            it.copy(
                current = snapshot,
                progress = progress,
                currentSpeedMs = speedMs,
                elapsedMs = elapsedMs,
                remainingMs = remainingMs,
                updatesSent = updatesSent,
                lastUpdateMs = snapshot.timestampMs
            )
        }
    }

    internal fun onPaused() {
        _state.update { it.copy(status = MockStatus.PAUSED) }
    }

    internal fun onResumed() {
        _state.update { it.copy(status = MockStatus.ACTIVE) }
    }

    internal fun onStopped(message: String?) {
        serviceRunning = false
        val configured = _state.value.status != MockStatus.NOT_CONFIGURED
        _state.update {
            it.copy(
                status = if (configured) MockStatus.READY else MockStatus.NOT_CONFIGURED,
                message = message,
                current = null,
                currentSpeedMs = 0f,
                remainingMs = 0
            )
        }
    }

    internal fun onError(message: String) {
        serviceRunning = false
        _state.update {
            it.copy(
                status = MockStatus.ERROR,
                message = message,
                current = null,
                currentSpeedMs = 0f,
                remainingMs = 0
            )
        }
    }
}
