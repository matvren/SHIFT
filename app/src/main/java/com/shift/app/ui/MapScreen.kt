package com.shift.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shift.app.data.Geo
import com.shift.app.data.GeoPoint
import com.shift.app.location.MockStatus
import com.shift.app.ui.theme.ShiftAmber
import java.util.Locale

@Composable
fun MapScreen(vm: ShiftViewModel, onOpenSetup: () -> Unit, onPicked: () -> Unit) {
    val s = LocalStrings.current
    val mock by vm.mock.collectAsStateWithLifecycle()
    val address by vm.address.collectAsStateWithLifecycle()
    val real by vm.realLocation.collectAsStateWithLifecycle()
    val persisted by vm.persisted.collectAsStateWithLifecycle()
    val focus by vm.focus.collectAsStateWithLifecycle()
    val plannedRoute by vm.route.collectAsStateWithLifecycle()
    val pickMode by vm.pickMode.collectAsStateWithLifecycle()
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val searching by vm.searching.collectAsStateWithLifecycle()

    val controller = remember { MapController() }
    val target = mock.target
    val pinTarget = if (pickMode == null) target else null

    val initialCenter = remember { focus?.point ?: target ?: real ?: GeoPoint(25.2048, 55.2708) }
    val initialZoom = remember {
        when {
            focus != null -> focus!!.zoom
            target != null -> 13.0
            real != null -> 12.0
            else -> 3.0
        }
    }

    val activeRoute = mock.route ?: plannedRoute
    val activePoint = if (mock.isRunning) mock.current?.point else null

    // Follow focus requests (search result, quick destination, favourites...)
    LaunchedEffect(focus?.nonce) {
        val f = focus ?: return@LaunchedEffect
        controller.animateTo(f.point, f.zoom)
        vm.consumeFocus()
    }

    Box(Modifier.fillMaxSize()) {
        ShiftMapView(
            controller = controller,
            initialCenter = initialCenter,
            initialZoom = initialZoom,
            target = pinTarget,
            real = real,
            active = activePoint,
            routePoints = activeRoute?.points,
            styleName = persisted.mapStyle,
            bottomAttributionInsetDp = 250,
            onTap = { p ->
                if (pickMode != null) {
                    vm.completePick(p)
                    onPicked()
                } else {
                    vm.onMapTap(p)
                }
            },
            onDragTarget = { p -> if (pickMode == null) vm.selectPoint(p) },
            modifier = Modifier.fillMaxSize()
        )

        // Top: search + banners
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            ShiftField(
                value = query,
                onValueChange = vm::onSearchQuery,
                placeholder = s.searchHint,
                leading = Icons.Rounded.Search,
                modifier = Modifier.fillMaxWidth(),
                trailing = {
                    when {
                        searching -> CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        query.isNotEmpty() -> Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { vm.clearSearch() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = s.close,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )

            if (query.trim().length >= 2) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        if (results.isEmpty() && !searching) {
                            Text(
                                s.noResults,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        results.take(6).forEachIndexed { index, item ->
                            if (index > 0) DividerLine()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.selectSearchResult(item) }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.LocationOn,
                                    null,
                                    Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.detail.isNotBlank()) {
                                        Text(
                                            item.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (pickMode != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (pickMode == com.shift.app.data.PickTarget.FROM) s.pickBannerFrom else s.pickBannerTo,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            s.cancel,
                            style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { vm.cancelPick() }
                        )
                    }
                }
            }
        }

        // Right: map controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp)
                .offset(y = (-24).dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircleIconButton(
                icon = Icons.Rounded.MyLocation,
                contentDescription = s.realLocation,
                onClick = {
                    val p = real ?: target
                    if (p != null) controller.animateTo(p, 15.0)
                },
                container = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
            )
            CircleIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Zoom in",
                onClick = { controller.zoomBy(1.0) },
                container = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
            )
            CircleIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Zoom out",
                onClick = { controller.zoomBy(-1.0) },
                container = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
            )
        }

        // Bottom: target card
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            TargetCard(
                vm = vm,
                onOpenSetup = onOpenSetup,
                target = target,
                address = address,
                isFavourite = vm.isFavourite(target)
            )
        }
    }
}

@Composable
private fun TargetCard(
    vm: ShiftViewModel,
    onOpenSetup: () -> Unit,
    target: GeoPoint?,
    address: String?,
    isFavourite: Boolean
) {
    val s = LocalStrings.current
    val mock by vm.mock.collectAsStateWithLifecycle()
    val knownName = mock.targetName?.takeIf { it.isNotBlank() }

    val title: String
    val subtitle: String
    if (target == null) {
        title = s.noLocationSelected
        subtitle = s.noLocationHint
    } else if (knownName != null) {
        title = knownName
        subtitle = address?.takeIf { it.isNotBlank() } ?: Geo.formatPoint(target)
    } else if (!address.isNullOrBlank()) {
        title = address!!
        subtitle = Geo.formatPoint(target)
    } else {
        title = Geo.formatPoint(target)
        subtitle = s.selectedLocation
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    LabelText(s.target)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (target != null) {
                    IconButton(onClick = { vm.toggleFavourite() }) {
                        Icon(
                            if (isFavourite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = s.favourites,
                            tint = if (isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (target != null) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoordChip(s.latitude, Geo.formatLat(target.lat), Modifier.weight(1f))
                    CoordChip(s.longitude, Geo.formatLon(target.lon), Modifier.weight(1f))
                }
            }

            if (mock.status == MockStatus.NOT_CONFIGURED) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenSetup)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(ShiftAmber)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        s.notConfiguredBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        s.openSetup,
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else if (mock.status == MockStatus.ERROR && !mock.message.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    mock.message ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (mock.isMoving) {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { mock.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {}
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    "${(mock.progress * 100).toInt()}%  ·  ${String.format(Locale.US, "%.1f", mock.currentSpeedMs * 3.6)} km/h  ·  ${Geo.formatTimer(mock.remainingMs)} ${s.remaining}",
                    style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(14.dp))
            when {
                mock.status == MockStatus.ACTIVE -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (mock.route != null) {
                            CircleIconButton(
                                icon = Icons.Rounded.Pause,
                                contentDescription = s.pause,
                                onClick = { vm.pauseMock() },
                                size = 50.dp,
                                iconSize = 22.dp,
                                container = MaterialTheme.colorScheme.surfaceVariant,
                                bordered = false
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        PrimaryButton(
                            text = s.stop,
                            onClick = { vm.stopMock() },
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Stop,
                            destructive = true
                        )
                    }
                }
                mock.status == MockStatus.PAUSED -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (mock.route != null) {
                            CircleIconButton(
                                icon = Icons.Rounded.Stop,
                                contentDescription = s.stop,
                                onClick = { vm.stopMock() },
                                size = 50.dp,
                                iconSize = 22.dp,
                                tint = MaterialTheme.colorScheme.error,
                                container = MaterialTheme.colorScheme.surfaceVariant,
                                bordered = false
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        PrimaryButton(
                            text = s.resume,
                            onClick = { vm.resumeMock() },
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.PlayArrow
                        )
                    }
                }
                else -> {
                    PrimaryButton(
                        text = s.start,
                        onClick = { vm.startStatic() },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.PlayArrow,
                        enabled = target != null && !mock.isTransitioning,
                        loading = mock.isTransitioning
                    )
                }
            }
        }
    }
}
