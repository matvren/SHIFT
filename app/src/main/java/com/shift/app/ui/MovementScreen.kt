package com.shift.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shift.app.data.Geo
import com.shift.app.data.GeoPoint
import com.shift.app.data.MoveMode
import com.shift.app.data.PickTarget
import com.shift.app.ui.theme.ShiftAmber
import java.util.Locale

fun modeLabel(m: MoveMode, s: UiStrings): String = when (m) {
    MoveMode.WALKING -> s.walking
    MoveMode.JOGGING -> s.jogging
    MoveMode.RUNNING -> s.running
    MoveMode.DRIVING -> s.driving
    MoveMode.CUSTOM -> s.custom
}

fun modeIcon(m: MoveMode): ImageVector = when (m) {
    MoveMode.WALKING -> Icons.Rounded.DirectionsWalk
    MoveMode.JOGGING -> Icons.Rounded.DirectionsRun
    MoveMode.RUNNING -> Icons.Rounded.Speed
    MoveMode.DRIVING -> Icons.Rounded.DirectionsCar
    MoveMode.CUSTOM -> Icons.Rounded.Tune
}

@Composable
fun MovementScreen(vm: ShiftViewModel, onPickOnMap: () -> Unit, onPreviewOnMap: () -> Unit) {
    val s = LocalStrings.current
    val mock by vm.mock.collectAsStateWithLifecycle()
    val real by vm.realLocation.collectAsStateWithLifecycle()
    val persisted by vm.persisted.collectAsStateWithLifecycle()
    val mode by vm.moveMode.collectAsStateWithLifecycle()
    val from by vm.moveFrom.collectAsStateWithLifecycle()
    val fromName by vm.moveFromName.collectAsStateWithLifecycle()
    val to by vm.moveTo.collectAsStateWithLifecycle()
    val toName by vm.moveToName.collectAsStateWithLifecycle()
    val speed by vm.moveSpeedKmh.collectAsStateWithLifecycle()
    val fixedDuration by vm.fixedDurationMin.collectAsStateWithLifecycle()
    val route by vm.route.collectAsStateWithLifecycle()
    val loading by vm.routeLoading.collectAsStateWithLifecycle()
    val notice by vm.routeNotice.collectAsStateWithLifecycle()
    val target = mock.target
    val address by vm.address.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.prepareMovementDefaults() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text(s.movement, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
        Text(
            if (s === EsStrings) "Recorre una ruta real con cada modo." else "Follow a real route with each mode.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Active movement controls
        if (mock.isMoving) {
            Spacer(Modifier.height(16.dp))
            val mRoute = mock.route
            ShiftCard(containerColor = MaterialTheme.colorScheme.surface) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LabelText(
                        if (mock.status == com.shift.app.location.MockStatus.PAUSED) s.statusPaused else s.moving,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${(mock.progress * 100).toInt()}%",
                        style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { mock.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {}
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat(
                        label = s.speed,
                        value = String.format(Locale.US, "%.1f km/h", mock.currentSpeedMs * 3.6)
                    )
                    Stat(
                        label = s.remaining,
                        value = Geo.formatTimer(mock.remainingMs)
                    )
                    Stat(
                        label = s.duration,
                        value = Geo.formatTimer(mock.elapsedMs)
                    )
                    Stat(
                        label = s.routePreview,
                        value = Geo.formatDistance((mRoute?.distanceM ?: 0.0) * mock.progress)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PrimaryButton(
                        text = if (mock.status == com.shift.app.location.MockStatus.PAUSED) s.resume else s.pause,
                        onClick = { if (mock.status == com.shift.app.location.MockStatus.PAUSED) vm.resumeMock() else vm.pauseMock() },
                        modifier = Modifier.weight(1f),
                        icon = if (mock.status == com.shift.app.location.MockStatus.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause
                    )
                    Spacer(Modifier.width(10.dp))
                    PrimaryButton(
                        text = s.stop,
                        onClick = { vm.stopMock() },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Stop,
                        destructive = true
                    )
                }
            }
        }

        // Mode selector
        Spacer(Modifier.height(18.dp))
        SectionHeader(title = s.movement)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MoveMode.entries.forEach { m ->
                val sel = m == mode
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { vm.setMoveMode(m) },
                    shape = CircleShape,
                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (sel) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            modeIcon(m),
                            null,
                            Modifier.size(16.dp),
                            tint = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            modeLabel(m, s),
                            style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                            color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // From / To
        Spacer(Modifier.height(16.dp))
        ShiftCard(contentPadding = 16.dp) {
            EndpointBlock(
                label = s.from,
                name = fromName,
                point = from,
                emptyText = if (s === EsStrings) "Elige el punto de partida" else "Choose the starting point",
                actions = {
                    EndpointChip(
                        text = s.useCurrentTarget,
                        enabled = target != null,
                        onClick = { target?.let { vm.setFrom(it, mock.targetName ?: address) } }
                    )
                    EndpointChip(
                        text = s.useRealLocation,
                        enabled = real != null,
                        onClick = { real?.let { vm.setFrom(it, s.myLocation) } }
                    )
                    EndpointChip(
                        text = s.pickOnMap,
                        enabled = true,
                        onClick = {
                            vm.startPick(PickTarget.FROM)
                            onPickOnMap()
                        }
                    )
                }
            )
            if (from != null && to != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircleIconButton(
                        icon = Icons.Rounded.SwapVert,
                        contentDescription = "Swap",
                        onClick = {
                            val f = from
                            val t = to
                            val fn = fromName
                            val tn = toName
                            vm.setFrom(t!!, tn)
                            vm.setTo(f!!, fn)
                        },
                        size = 36.dp,
                        iconSize = 18.dp,
                        container = MaterialTheme.colorScheme.surfaceVariant,
                        bordered = false
                    )
                }
            } else {
                Spacer(Modifier.height(10.dp))
            }
            EndpointBlock(
                label = s.to,
                name = toName,
                point = to,
                emptyText = if (s === EsStrings) "Elige el destino" else "Choose the destination",
                actions = {
                    EndpointChip(
                        text = s.useCurrentTarget,
                        enabled = target != null,
                        onClick = { target?.let { vm.setTo(it, mock.targetName ?: address) } }
                    )
                    EndpointChip(
                        text = s.useRealLocation,
                        enabled = real != null,
                        onClick = { real?.let { vm.setTo(it, s.myLocation) } }
                    )
                    EndpointChip(
                        text = s.pickOnMap,
                        enabled = true,
                        onClick = {
                            vm.startPick(PickTarget.TO)
                            onPickOnMap()
                        }
                    )
                }
            )
        }

        // Speed + duration
        Spacer(Modifier.height(14.dp))
        ShiftCard(contentPadding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.speed, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.weight(1f))
                Text(
                    String.format(Locale.US, "%.1f km/h", speed),
                    style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = speed,
                onValueChange = { vm.setMoveSpeed(it) },
                valueRange = mode.minKmh..mode.maxKmh,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${mode.minKmh.toInt()} km/h", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${mode.maxKmh.toInt()} km/h", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            DividerLine(Modifier.padding(vertical = 12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.duration, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        if (fixedDuration == null) s.autoDuration
                        else "${fixedDuration!!.toInt()} min",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = fixedDuration != null,
                    onCheckedChange = { if (it) vm.setFixedDuration(15f) else vm.setFixedDuration(null) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        uncheckedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }
            fixedDuration?.let { fd ->
                Slider(
                    value = fd,
                    onValueChange = { vm.setFixedDuration(it) },
                    valueRange = 1f..120f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }

            DividerLine(Modifier.padding(vertical = 12.dp))

            Text(s.updateEvery, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(500, 1000, 2000, 5000).forEach { ms ->
                    val sel = persisted.updateIntervalMs == ms
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { vm.setUpdateInterval(ms) },
                        shape = CircleShape,
                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, if (sel) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            if (ms < 1000) "${ms / 100.0} s" else "${ms / 1000} s",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Route result
        if (route != null && !mock.isMoving) {
            Spacer(Modifier.height(14.dp))
            ShiftCard(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), contentPadding = 16.dp) {
                LabelText(s.routeReady, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "${Geo.formatDistance(route!!.distanceM)}  ·  ${Geo.formatDuration(route!!.distanceM / vm.effectiveSpeedMs(route))}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                val kind = when {
                    route!!.straightLine -> if (s === EsStrings) "Línea recta" else "Straight line"
                    mode.foot -> if (s === EsStrings) "Ruta peatonal" else "Pedestrian route"
                    else -> if (s === EsStrings) "Ruta en coche" else "Driving route"
                }
                Text(
                    "$kind · ${modeLabel(mode, s)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        notice?.let {
            Spacer(Modifier.height(10.dp))
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = ShiftAmber
            )
        }

        if (!mock.isMoving) {
            Spacer(Modifier.height(18.dp))
            if (route == null) {
                PrimaryButton(
                    text = if (loading) s.routeLoading else s.calculateRoute,
                    onClick = { vm.planRoute() },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Route,
                    enabled = from != null && to != null && !loading,
                    loading = loading
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SecondaryButton(
                        text = s.previewOnMap,
                        onClick = onPreviewOnMap,
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Map
                    )
                    Spacer(Modifier.width(10.dp))
                    PrimaryButton(
                        text = s.startMovement,
                        onClick = { vm.startMovement() },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.PlayArrow,
                        enabled = !mock.isTransitioning,
                        loading = mock.isTransitioning
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                s.startAndDestinationNeeded,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        LabelText(label)
        Spacer(Modifier.height(3.dp))
        Text(
            value,
            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun EndpointBlock(
    label: String,
    name: String?,
    point: GeoPoint?,
    emptyText: String,
    actions: @Composable () -> Unit
) {
    Column {
        LabelText(label)
        Spacer(Modifier.height(5.dp))
        Text(
            when {
                name != null && name.isNotBlank() && point != null -> name
                point != null -> Geo.formatPoint(point)
                else -> emptyText
            },
            style = MaterialTheme.typography.titleMedium,
            color = if (point == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (point != null && name != null) {
            Text(
                Geo.formatPoint(point),
                style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { actions() }
    }
}

@Composable
private fun EndpointChip(text: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
