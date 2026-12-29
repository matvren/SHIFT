package com.shift.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shift.app.data.Geo
import com.shift.app.data.GeoPoint
import com.shift.app.data.Places
import com.shift.app.data.QuickPlace
import com.shift.app.location.MockStatus

private fun catLabel(key: String?, es: Boolean): String = when (key) {
    null -> if (es) "Todos" else "All"
    Places.CAT_POPULAR -> if (es) "Popular" else "Popular"
    Places.CAT_CITIES -> if (es) "Ciudades" else "Cities"
    Places.CAT_LUXURY -> if (es) "Lujo" else "Luxury"
    Places.CAT_BEACHES -> if (es) "Playas" else "Beaches"
    Places.CAT_EUROPE -> if (es) "Europa" else "Europe"
    Places.CAT_NA -> if (es) "Norteamérica" else "North America"
    Places.CAT_ASIA -> if (es) "Asia" else "Asia"
    else -> if (es) "Personalizados" else "Custom"
}

@Composable
fun QuickLocationsScreen(vm: ShiftViewModel) {
    val s = LocalStrings.current
    val es = s === EsStrings
    val persisted by vm.persisted.collectAsStateWithLifecycle()
    val mock by vm.mock.collectAsStateWithLifecycle()

    var category by remember { mutableStateOf<String?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<QuickPlace?>(null) }
    var deleting by remember { mutableStateOf<QuickPlace?>(null) }

    val all = remember(persisted.customs) { Places.premade + persisted.customs }
    val filtered = remember(all, category) {
        if (category == null) all else all.filter { it.categories.contains(category) }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        s.quickDestinations,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        s.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                CircleIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = s.addCustomPlace,
                    onClick = { showAdd = true },
                    size = 44.dp,
                    container = MaterialTheme.colorScheme.primary,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    bordered = false
                )
            }

            val target = mock.target
            if (target != null) {
                Spacer(Modifier.height(16.dp))
                ShiftCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f), contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            LabelText(s.selected)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                mock.targetName?.takeIf { it.isNotBlank() } ?: Geo.formatPoint(target),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                Geo.formatPoint(target),
                                style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        when {
                            mock.status == MockStatus.ACTIVE -> PrimaryButton(
                                text = s.stop,
                                onClick = { vm.stopMock() },
                                icon = Icons.Rounded.Stop,
                                destructive = true
                            )
                            mock.status == MockStatus.PAUSED -> PrimaryButton(
                                text = s.resume,
                                onClick = { vm.resumeMock() },
                                icon = Icons.Rounded.PlayArrow
                            )
                            else -> PrimaryButton(
                                text = s.start,
                                onClick = { vm.startStatic() },
                                icon = Icons.Rounded.PlayArrow,
                                enabled = !mock.isTransitioning
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val cats: List<String?> = listOf<String?>(null) + Places.categories
                cats.forEach { cat ->
                    val sel = category == cat
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { category = cat },
                        shape = CircleShape,
                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (sel) Color.Transparent else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            catLabel(cat, es),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                            color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    ShiftCard {
                        Column {
                            Text(s.customPlaces, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(4.dp))
                            Text(s.customPlacesHint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(12.dp))
                            SecondaryButton(
                                text = s.addCustomPlace,
                                onClick = { showAdd = true },
                                icon = Icons.Rounded.Add
                            )
                        }
                    }
                }
            }
            items(filtered, key = { it.id }) { place ->
                val isSelected = mock.target != null && Geo.distanceMeters(GeoPoint(place.lat, place.lon), mock.target!!) < 25.0
                PlaceRow(
                    place = place,
                    selected = isSelected,
                    onSelect = { vm.selectQuick(place) },
                    onEdit = if (place.custom) ({ editing = place }) else null,
                    onDelete = if (place.custom) ({ deleting = place }) else null
                )
            }
            if (category == Places.CAT_POPULAR) {
                item { Spacer(Modifier.height(2.dp)) }
            }
        }
    }

    if (showAdd) {
        CustomPlaceDialog(
            initial = null,
            currentTarget = mock.target,
            onDismiss = { showAdd = false },
            onSave = { name, lat, lon ->
                vm.addCustomPlace(name, lat, lon)
                showAdd = false
            }
        )
    }
    editing?.let { place ->
        CustomPlaceDialog(
            initial = place,
            currentTarget = mock.target,
            onDismiss = { editing = null },
            onSave = { name, lat, lon ->
                vm.updateCustomPlace(place.id, name, lat, lon)
                editing = null
            }
        )
    }
    deleting?.let { place ->
        ShiftDialog(
            title = s.delete,
            onDismiss = { deleting = null },
            confirmText = s.delete,
            onConfirm = {
                vm.deleteCustomPlace(place.id)
                deleting = null
            },
            destructive = true
        ) {
            Text(
                "${place.name} — ${Geo.formatPoint(GeoPoint(place.lat, place.lon))}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlaceRow(
    place: QuickPlace,
    selected: Boolean,
    onSelect: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    val tz = remember(place.id) { Places.localTime(place.tz) }
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Monogram(place.code, size = 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                place.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            val sub = buildString {
                append(place.country)
                if (tz != null) append(" · $tz")
            }
            Text(
                sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                Geo.formatPoint(GeoPoint(place.lat, place.lon)),
                style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
            )
        }
        if (onEdit != null && onDelete != null) {
            IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
            }
        } else {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        null,
                        Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            } else {
                Icon(
                    Icons.Rounded.ChevronRight,
                    null,
                    Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun CustomPlaceDialog(
    initial: QuickPlace?,
    currentTarget: GeoPoint?,
    onDismiss: () -> Unit,
    onSave: (String, Double, Double) -> Unit
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var lat by remember { mutableStateOf(initial?.let { Geo.formatLat(it.lat) } ?: "") }
    var lon by remember { mutableStateOf(initial?.let { Geo.formatLon(it.lon) } ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    ShiftDialog(
        title = if (initial == null) s.addCustomPlace else s.editCustomPlace,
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
