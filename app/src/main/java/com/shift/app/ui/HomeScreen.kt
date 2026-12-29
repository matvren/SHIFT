package com.shift.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shift.app.data.Geo
import com.shift.app.data.Places
import com.shift.app.data.QuickPlace
import com.shift.app.location.MockStatus
import com.shift.app.ui.theme.ShiftAmber
import java.util.Locale

@Composable
fun HomeScreen(
    vm: ShiftViewModel,
    onOpenMap: () -> Unit,
    onOpenQuick: () -> Unit,
    onOpenRecents: () -> Unit,
    onOpenFavourites: () -> Unit,
    onOpenSetup: () -> Unit
) {
    val s = LocalStrings.current
    val mock by vm.mock.collectAsStateWithLifecycle()
    val persisted by vm.persisted.collectAsStateWithLifecycle()
    val address by vm.address.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Wordmark()
            StatusPill(mock.status)
        }

        Spacer(Modifier.height(20.dp))
        HeroCard(vm = vm, onOpenMap = onOpenMap, onOpenSetup = onOpenSetup)

        Spacer(Modifier.height(26.dp))
        val popular = remember { Places.premade.filter { it.categories.contains(Places.CAT_POPULAR) } }
        SectionHeader(
            title = s.quickDestinations,
            actionText = s.seeAll,
            onAction = onOpenQuick
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(contentPadding = PaddingValues(end = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(popular, key = { it.id }) { place ->
                QuickMiniCard(place) {
                    vm.selectQuick(place)
                    onOpenMap()
                }
            }
        }

        if (persisted.favourites.isNotEmpty()) {
            Spacer(Modifier.height(26.dp))
            SectionHeader(title = s.favourites, actionText = s.seeAll, onAction = onOpenFavourites)
            Spacer(Modifier.height(12.dp))
            ShiftCard(contentPadding = 0.dp) {
                persisted.favourites.take(3).forEachIndexed { index, fav ->
                    if (index > 0) DividerLine(Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                vm.selectFavourite(fav)
                                onOpenMap()
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Star,
                            null,
                            Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                fav.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                Geo.formatPoint(fav.point),
                                style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(26.dp))
        SectionHeader(
            title = s.recents,
            actionText = if (persisted.recents.isNotEmpty()) s.seeAll else null,
            onAction = if (persisted.recents.isNotEmpty()) onOpenRecents else null
        )
        Spacer(Modifier.height(12.dp))
        if (persisted.recents.isEmpty()) {
            ShiftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.History,
                        null,
                        Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        s.recentsEmptyHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            ShiftCard(contentPadding = 0.dp) {
                persisted.recents.take(3).forEachIndexed { index, recent ->
                    if (index > 0) DividerLine(Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                vm.selectRecent(recent)
                                onOpenMap()
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.History,
                            null,
                            Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                recent.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                Geo.formatPoint(recent.point),
                                style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        Text(
            s.tagline,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun HeroCard(vm: ShiftViewModel, onOpenMap: () -> Unit, onOpenSetup: () -> Unit) {
    val s = LocalStrings.current
    val mock by vm.mock.collectAsStateWithLifecycle()
    val address by vm.address.collectAsStateWithLifecycle()
    val target = mock.target

    val title: String
    val subtitle: String
    if (target == null) {
        title = s.noLocationSelected
        subtitle = s.noLocationHint
    } else {
        val knownName = mock.targetName?.takeIf { it.isNotBlank() }
        if (knownName != null) {
            title = knownName
            subtitle = address?.takeIf { it.isNotBlank() } ?: Geo.formatPoint(target)
        } else if (!address.isNullOrBlank()) {
            title = address!!
            subtitle = Geo.formatPoint(target)
        } else {
            title = Geo.formatPoint(target)
            subtitle = s.selectedLocation
        }
    }

    ShiftCard(contentPadding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LabelText(if (mock.isRunning || mock.isTransitioning) s.mockLocation else s.selectedLocation)
            Spacer(Modifier.weight(1f))
            if (mock.status == MockStatus.ACTIVE) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (mock.route != null) s.moving else s.statusActive,
                        style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (target != null) {
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoordChip(s.latitude, Geo.formatLat(target.lat), Modifier.weight(1f))
                CoordChip(s.longitude, Geo.formatLon(target.lon), Modifier.weight(1f))
            }
        }

        if (mock.isMoving) {
            Spacer(Modifier.height(16.dp))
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
            Spacer(Modifier.height(8.dp))
            Text(
                "${(mock.progress * 100).toInt()}%  ·  ${String.format(Locale.US, "%.1f", mock.currentSpeedMs * 3.6)} km/h  ·  ${Geo.formatTimer(mock.remainingMs)} ${s.remaining}",
                style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (mock.status == MockStatus.NOT_CONFIGURED) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ShiftAmber.copy(alpha = 0.10f))
                    .clickable(onClick = onOpenSetup)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(ShiftAmber)
                )
                Spacer(Modifier.width(9.dp))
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
        }

        if (mock.status == MockStatus.ERROR && !mock.message.isNullOrBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(
                mock.message ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(18.dp))
        when {
            mock.status == MockStatus.ACTIVE -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (mock.route != null) {
                        CircleIconButton(
                            icon = Icons.Rounded.Pause,
                            contentDescription = s.pause,
                            onClick = { vm.pauseMock() },
                            size = 52.dp,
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
                            size = 52.dp,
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircleIconButton(
                        icon = Icons.Rounded.Map,
                        contentDescription = s.openMap,
                        onClick = onOpenMap,
                        size = 52.dp,
                        iconSize = 22.dp,
                        container = MaterialTheme.colorScheme.surfaceVariant,
                        bordered = false
                    )
                    Spacer(Modifier.width(10.dp))
                    PrimaryButton(
                        text = s.start,
                        onClick = { vm.startStatic() },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.PlayArrow,
                        enabled = target != null && !mock.isTransitioning,
                        loading = mock.isTransitioning
                    )
                }
            }
        }
    }
}

@Composable
fun CoordChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        LabelText(label)
        Spacer(Modifier.height(3.dp))
        Text(
            value,
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickMiniCard(place: QuickPlace, onClick: () -> Unit) {
    val tz = remember(place.id) { Places.localTime(place.tz) }
    Surface(
        modifier = Modifier
            .width(150.dp)
            .height(98.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    place.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    place.country,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (tz != null) {
                    Text(
                        tz,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    "${place.code} · ${Geo.formatLat(place.lat).take(6)}",
                    style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
