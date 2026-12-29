package com.shift.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shift.app.BuildConfig
import com.shift.app.R
import com.shift.app.data.Geo
import com.shift.app.data.GeoPoint
import com.shift.app.data.RecentPlace
import com.shift.app.data.SavedPlace
import com.shift.app.location.MockController
import com.shift.app.location.MockStatus
import kotlinx.coroutines.delay

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 10.dp, end = 20.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
            size = 42.dp,
            container = Color.Transparent,
            bordered = false
        )
        Spacer(Modifier.width(6.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        action?.invoke()
    }
}

// ---------------- Favourites ----------------

@Composable
fun FavouritesScreen(vm: ShiftViewModel, onBack: () -> Unit, onOpenMap: () -> Unit) {
    val s = LocalStrings.current
    val persisted by vm.persisted.collectAsStateWithLifecycle()
    val mock by vm.mock.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<SavedPlace?>(null) }
    var deleting by remember { mutableStateOf<SavedPlace?>(null) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(s.favourites, onBack)
        if (persisted.favourites.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Rounded.StarOutline,
                    null,
                    Modifier.size(38.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text(s.noFavourites, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    s.favouritesEmptyHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(persisted.favourites, key = { it.id }) { fav ->
                    val selected = mock.target != null && Geo.distanceMeters(fav.point, mock.target!!) < 25.0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                vm.selectFavourite(fav)
                                onOpenMap()
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Star,
                                null,
                                Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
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
                        IconButton(onClick = { editing = fav }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { deleting = fav }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    editing?.let { fav ->
        CoordsDialog(
            title = s.edit,
            initialName = fav.name,
            initialLat = fav.lat,
            initialLon = fav.lon,
            currentTarget = mock.target,
            onDismiss = { editing = null },
            onSave = { name, lat, lon ->
                vm.updateFavourite(fav.id, name, lat, lon)
                editing = null
            }
        )
    }
    deleting?.let { fav ->
        ShiftDialog(
            title = s.delete,
            onDismiss = { deleting = null },
            confirmText = s.delete,
            onConfirm = {
                vm.removeFavourite(fav.id)
                deleting = null
            },
            destructive = true
        ) {
            Text(
                "${fav.name} — ${Geo.formatPoint(fav.point)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------- Recents ----------------

@Composable
fun RecentsScreen(vm: ShiftViewModel, onBack: () -> Unit, onOpenMap: () -> Unit) {
    val s = LocalStrings.current
    val persisted by vm.persisted.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(s.recents, onBack, action = {
            if (persisted.recents.isNotEmpty()) {
                Text(
                    s.delete,
                    style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { persisted.recents.forEach { vm.removeRecent(it.id) } }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        })
        if (persisted.recents.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Rounded.History,
                    null,
                    Modifier.size(38.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text(s.noRecents, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    s.recentsEmptyHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(persisted.recents, key = { it.id }) { recent ->
                    RecentRow(
                        recent = recent,
                        onClick = {
                            vm.selectRecent(recent)
                            onOpenMap()
                        },
                        onDelete = { vm.removeRecent(recent.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentRow(recent: RecentPlace, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.History,
                null,
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
        IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
            Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------------- Shared edit dialog ----------------

@Composable
fun CoordsDialog(
    title: String,
    initialName: String,
    initialLat: Double,
    initialLon: Double,
    currentTarget: GeoPoint?,
    onDismiss: () -> Unit,
    onSave: (String, Double, Double) -> Unit
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf(initialName) }
    var lat by remember { mutableStateOf(Geo.formatLat(initialLat)) }
    var lon by remember { mutableStateOf(Geo.formatLon(initialLon)) }
    var error by remember { mutableStateOf<String?>(null) }

    ShiftDialog(
        title = title,
        onDismiss = onDismiss,
        confirmText = s.save,
        onConfirm = {
            val la = lat.trim().replace(',', '.').toDoubleOrNull()
            val lo = lon.trim().replace(',', '.').toDoubleOrNull()
            when {
                name.isBlank() -> error = s.nameRequired
                la == null || lo == null || !Geo.validCoords(la, lo) -> error = s.invalidCoordinates
                else -> onSave(name.trim(), la, lo)
            }
        }
    ) {
        Text(s.nameLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        ShiftField(value = name, onValueChange = { name = it; error = null }, placeholder = s.nameLabel)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text(s.latitude, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                ShiftField(
                    value = lat,
                    onValueChange = { lat = it; error = null },
                    placeholder = "48.8566",
                    keyboardType = KeyboardType.Decimal
                )
            }
            Column(Modifier.weight(1f)) {
                Text(s.longitude, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                ShiftField(
                    value = lon,
                    onValueChange = { lon = it; error = null },
                    placeholder = "2.3522",
                    keyboardType = KeyboardType.Decimal
                )
            }
        }
        if (currentTarget != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                s.useSelectedLocation,
                style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        lat = Geo.formatLat(currentTarget.lat)
                        lon = Geo.formatLon(currentTarget.lon)
                        error = null
                    }
                    .padding(vertical = 4.dp)
            )
        }
        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

// ---------------- Diagnostics ----------------

@Composable
private fun DiagCard(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(bottom = 14.dp)) {
        LabelText(title, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
        ShiftCard(contentPadding = 16.dp) { content() }
    }
}

@Composable
private fun DiagRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.2f)
        )
    }
}

@Composable
fun DiagnosticsScreen(vm: ShiftViewModel, onBack: () -> Unit) {
    val s = LocalStrings.current
    val ctx = LocalContext.current
    val mock by vm.mock.collectAsStateWithLifecycle()
    val real by vm.realLocation.collectAsStateWithLifecycle()
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
            vm.refreshConfig()
        }
    }

    val configured = remember(tick, mock.status) { MockController.isConfigured(ctx) }
    val lm = remember { ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager }
    val providers = remember(tick) { runCatching { lm.allProviders }.getOrDefault(emptyList()) }
    val gpsEnabled = remember(tick) { runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) }
    val networkEnabled = remember(tick) { runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) }
    val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val notifPerm = if (Build.VERSION.SDK_INT >= 33) {
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true
    val notifEnabled = remember(tick) { runCatching { NotificationManagerCompat.from(ctx).areNotificationsEnabled() }.getOrDefault(false) }

    val okColor = MaterialTheme.colorScheme.primary
    val badColor = MaterialTheme.colorScheme.error
    val warnColor = com.shift.app.ui.theme.ShiftAmber

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(s.diagnostics, onBack, action = {
            Text(
                s.refresh,
                style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        tick++
                        vm.refreshConfig()
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        })
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            DiagCard(s.mockSection) {
                DiagRow(s.configuredStatus, if (configured) s.yes else s.no, if (configured) okColor else badColor)
                DiagRow(s.statusActive, mock.status.name.lowercase().replaceFirstChar { it.uppercase() }, if (mock.status == MockStatus.ERROR) badColor else MaterialTheme.colorScheme.onSurface)
                DiagRow(s.serviceStatus, if (MockController.serviceRunning) s.yes else s.no)
                DiagRow("Test provider active", if (mock.isRunning) s.yes else s.no)
                DiagRow(s.errorLabel, mock.message ?: "—", if (mock.message != null) warnColor else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            DiagCard(s.permissions) {
                DiagRow("ACCESS_FINE_LOCATION", if (fine) s.yes else s.no, if (fine) okColor else badColor)
                DiagRow("ACCESS_COARSE_LOCATION", if (coarse) s.yes else s.no, if (coarse) okColor else badColor)
                DiagRow("POST_NOTIFICATIONS", if (notifPerm) s.yes else s.no, if (notifPerm) okColor else warnColor)
                DiagRow("Notifications enabled", if (notifEnabled) s.yes else s.no, if (notifEnabled) okColor else warnColor)
            }
            DiagCard(s.providerStatus) {
                DiagRow("GPS provider enabled", if (gpsEnabled) s.yes else s.no, if (gpsEnabled) okColor else warnColor)
                DiagRow("Network provider enabled", if (networkEnabled) s.yes else s.no, if (networkEnabled) okColor else warnColor)
                DiagRow(s.providersAvailable, providers.joinToString(", ").ifBlank { "—" })
                DiagRow(s.realLocation, real?.let { Geo.formatPoint(it) } ?: "—")
            }
            DiagCard(s.coordinates) {
                DiagRow(s.target, mock.target?.let { Geo.formatPoint(it) } ?: "—")
                DiagRow(s.mockLocation, mock.current?.let { Geo.formatPoint(it.point) } ?: "—", if (mock.current != null) okColor else MaterialTheme.colorScheme.onSurfaceVariant)
                DiagRow(s.accuracy, mock.current?.let { "${it.accuracy} m" } ?: "—")
                DiagRow("Speed", mock.current?.let { String.format(java.util.Locale.US, "%.1f km/h", it.speedMs * 3.6) } ?: "—")
                DiagRow("Bearing", mock.current?.let { String.format(java.util.Locale.US, "%.0f°", it.bearing) } ?: "—")
                DiagRow(s.lastUpdate, Geo.formatClock(mock.lastUpdateMs))
                DiagRow(s.updatesSent, mock.updatesSent.toString())
                DiagRow(s.movement, mock.movementMode?.let { modeLabel(it, s) } ?: "—")
                DiagRow("Progress", if (mock.route != null) "${(mock.progress * 100).toInt()}%" else "—")
            }
            DiagCard(s.troubleshooting) {
                val tips = buildList {
                    if (!configured) add("SHIFT is not the selected mock location app. Open the setup guide and select SHIFT under Developer options > Select mock location app.")
                    if (!fine && !coarse) add("Location permission is not granted. SHIFT needs it to read your real location and to run its foreground service.")
                    if (!notifEnabled || !notifPerm) add("Notifications are off. The status notification may be hidden on Android 13 and newer. Enable notifications for SHIFT in system settings.")
                    if (mock.status == MockStatus.ERROR) add(mock.message ?: "The last start attempt failed. Read the error above, then press Start again.")
                    if (!gpsEnabled && !mock.isRunning) add("The device GPS provider is off. Turn on device location in Android settings.")
                    if (mock.status == MockStatus.ACTIVE) add("Mock location is active. Apps that read locations through Android receive these coordinates. Apps that detect mock locations can still reject them.")
                    if (mock.status == MockStatus.PAUSED) add("Mock location is paused. Press Resume to continue sending coordinates.")
                    if (isEmpty()) add("No problems found. All checks passed.")
                }
                tips.forEachIndexed { index, tip ->
                    if (index > 0) Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier
                                .padding(top = 6.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(tip, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            Text(
                "All values on this screen are read live from Android and from the SHIFT service.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 28.dp)
            )
        }
    }
}

// ---------------- About / Info ----------------

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            CircleIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                size = 42.dp,
                container = Color.Transparent,
                bordered = false
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Image(
                    painter = painterResource(R.drawable.ic_pin_marker),
                    contentDescription = null,
                    modifier = Modifier.size(width = 30.dp, height = 38.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    "SHIFT",
                    style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.5.sp),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(s.aboutTagline, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        ShiftCard {
            Text(s.aboutBody, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(14.dp))
        ShiftCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
            LabelText("Credits")
            Spacer(Modifier.height(8.dp))
            Text(s.credits, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Text(
                "Built with Kotlin, Jetpack Compose, Material 3, MapLibre and Android LocationManager.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
fun InfoScreen(title: String, body: String, onBack: () -> Unit, extra: (@Composable () -> Unit)? = null) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title, onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            ShiftCard {
                Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, lineHeight = 23.sp)
            }
            extra?.invoke()
            Spacer(Modifier.height(28.dp))
        }
    }
}

// ---------------- Onboarding ----------------

@Composable
fun OnboardingScreen(vm: ShiftViewModel, firstLaunch: Boolean, onDone: () -> Unit) {
    val s = LocalStrings.current
    val ctx = LocalContext.current
    val mock by vm.mock.collectAsStateWithLifecycle()
    var tick by remember { mutableIntStateOf(0) }
    var checkedAt by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            vm.refreshConfig()
            tick++
            delay(1500)
        }
    }
    val configured = remember(tick, mock.status) { MockController.isConfigured(ctx) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(26.dp))
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Image(
                painter = painterResource(R.drawable.ic_splash_symbol),
                contentDescription = null,
                modifier = Modifier.size(76.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "SHIFT",
            style = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 6.sp),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(2.dp))
        Text(s.tagline, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(14.dp))
        Text(
            s.onboardingIntro,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(22.dp))
        val steps = listOf(
            s.step1Title to s.step1Text,
            s.step2Title to s.step2Text,
            s.step3Title to s.step3Text,
            s.step4Title to s.step4Text
        )
        steps.forEachIndexed { index, (title, text) ->
            if (index > 0) Spacer(Modifier.height(10.dp))
            ShiftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${index + 1}",
                            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(3.dp))
                        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 17.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        ShiftCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = if (configured) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
            else com.shift.app.ui.theme.ShiftAmber.copy(alpha = 0.10f),
            contentPadding = 16.dp
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (configured) MaterialTheme.colorScheme.primary else com.shift.app.ui.theme.ShiftAmber),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (configured) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowBack,
                        null,
                        Modifier.size(16.dp),
                        tint = if (configured) MaterialTheme.colorScheme.onPrimary else Color(0xFF2B1B02)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    LabelText(s.configuredStatus)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        if (configured) s.configured else s.notConfigured,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (checkedAt != null) {
                        Text(
                            "Checked at $checkedAt",
                            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = if (firstLaunch) s.getStarted else s.done,
            onClick = {
                if (firstLaunch) vm.setOnboarded()
                onDone()
            },
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.Check
        )
        Spacer(Modifier.height(10.dp))
        SecondaryButton(
            text = s.openDevOptions,
            onClick = { openDeveloperOptions(ctx) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        SecondaryButton(
            text = s.verifyConfig,
            onClick = {
                vm.refreshConfig()
                tick++
                checkedAt = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(28.dp))
    }
}
