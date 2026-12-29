package com.shift.app.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

fun openDeveloperOptions(ctx: Context) {
    val intents = listOf(
        Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS"),
        Intent(AndroidSettings.ACTION_APPLICATION_SETTINGS),
        Intent(AndroidSettings.ACTION_SETTINGS)
    )
    for (i in intents) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            return
        } catch (_: Exception) {
        }
    }
}

fun openNotificationSettings(ctx: Context) {
    try {
        val i = Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, ctx.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    } catch (_: Exception) {
        openAppDetails(ctx)
    }
}

fun openAppDetails(ctx: Context) {
    try {
        ctx.startActivity(
            Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${ctx.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
    }
}

fun openBatterySettings(ctx: Context) {
    try {
        ctx.startActivity(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        openAppDetails(ctx)
    }
}

@Composable
fun SettingRow(
    icon: ImageVector,
    title: String,
    value: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (value != null) {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            Icons.Rounded.ChevronRight,
            null,
            Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun GroupLabel(text: String) {
    LabelText(
        text,
        modifier = Modifier.padding(start = 4.dp, top = 22.dp, bottom = 9.dp)
    )
}

@Composable
fun SettingsScreen(
    vm: ShiftViewModel,
    onOpenFavourites: () -> Unit,
    onOpenRecents: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenBackground: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSetup: () -> Unit
) {
    val s = LocalStrings.current
    val persisted by vm.persisted.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var dialog by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text(s.settings, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)

        GroupLabel(s.appearance)
        ShiftCard(contentPadding = 0.dp) {
            SettingRow(
                icon = Icons.Rounded.DarkMode,
                title = s.theme,
                value = when (persisted.theme) {
                    "LIGHT" -> s.themeLight
                    "SYSTEM" -> s.themeSystem
                    else -> s.themeDark
                },
                onClick = { dialog = "theme" }
            )
            DividerLine()
            SettingRow(
                icon = Icons.Rounded.Language,
                title = s.language,
                value = if (persisted.language == "ES") "Español" else "English",
                onClick = { dialog = "language" }
            )
        }
        Text(
            s.languageNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp)
        )

        GroupLabel(s.mapPreferences)
        ShiftCard(contentPadding = 0.dp) {
            SettingRow(
                icon = Icons.Rounded.Layers,
                title = s.mapStyle,
                value = if (persisted.mapStyle == "LIGHT") s.mapStyleLight else s.mapStyleDark,
                onClick = { dialog = "map" }
            )
        }

        GroupLabel(s.mockSection)
        ShiftCard(contentPadding = 0.dp) {
            SettingRow(
                icon = Icons.Rounded.Schedule,
                title = s.updateInterval,
                value = if (persisted.updateIntervalMs < 1000) "${persisted.updateIntervalMs / 100.0} s" else "${persisted.updateIntervalMs / 1000} s",
                onClick = { dialog = "interval" }
            )
            DividerLine()
            SettingRow(
                icon = Icons.Rounded.GpsFixed,
                title = s.accuracy,
                value = "${persisted.accuracyM.toInt()} m",
                onClick = { dialog = "accuracy" }
            )
            DividerLine()
            SettingRow(
                icon = Icons.Rounded.Tune,
                title = s.setupGuide,
                onClick = onOpenSetup
            )
        }

        GroupLabel(s.notificationSettings)
        ShiftCard(contentPadding = 0.dp) {
            SwitchRow(
                icon = Icons.Rounded.Notifications,
                title = s.detailedNotification,
                subtitle = s.detailedNotificationDesc,
                checked = persisted.detailedNotification,
                onCheckedChange = { vm.setDetailedNotification(it) }
            )
            DividerLine()
            SettingRow(
                icon = Icons.Rounded.NightsStay,
                title = s.systemNotificationSettings,
                onClick = { openNotificationSettings(ctx) }
            )
        }

        GroupLabel(s.recents)
        ShiftCard(contentPadding = 0.dp) {
            SettingRow(
                icon = Icons.Rounded.Star,
                title = s.favourites,
                value = persisted.favourites.size.toString(),
                onClick = onOpenFavourites
            )
            DividerLine()
            SettingRow(
                icon = Icons.Rounded.History,
                title = s.recents,
                value = persisted.recents.size.toString(),
                onClick = onOpenRecents
            )
        }

        GroupLabel(s.diagnostics)
        ShiftCard(contentPadding = 0.dp) {
            SettingRow(
                icon = Icons.Rounded.BugReport,
                title = s.diagnostics,
                onClick = onOpenDiagnostics
            )
            DividerLine()
            SettingRow(
                icon = Icons.Rounded.NightsStay,
                title = s.backgroundOperation,
                onClick = onOpenBackground
            )
            DividerLine()
            SettingRow(
                icon = Icons.Rounded.PrivacyTip,
                title = s.privacy,
                onClick = onOpenPrivacy
            )
            DividerLine()
            SettingRow(
                icon = Icons.Rounded.Info,
                title = s.about,
                onClick = onOpenAbout
            )
        }

        Spacer(Modifier.height(30.dp))
    }

    when (dialog) {
        "theme" -> SelectionDialog(
            title = s.theme,
            options = listOf("SYSTEM" to s.themeSystem, "DARK" to s.themeDark, "LIGHT" to s.themeLight),
            selected = persisted.theme,
            onSelect = { vm.setTheme(it); dialog = null },
            onDismiss = { dialog = null }
        )
        "language" -> SelectionDialog(
            title = s.language,
            options = listOf("EN" to "English", "ES" to "Español"),
            selected = persisted.language,
            onSelect = { vm.setLanguage(it); dialog = null },
            onDismiss = { dialog = null }
        )
        "map" -> SelectionDialog(
            title = s.mapStyle,
            options = listOf("DARK" to s.mapStyleDark, "LIGHT" to s.mapStyleLight),
            selected = persisted.mapStyle,
            onSelect = { vm.setMapStyle(it); dialog = null },
            onDismiss = { dialog = null }
        )
        "interval" -> SelectionDialog(
            title = s.updateInterval,
            options = listOf("500" to "0.5 s", "1000" to "1 s", "2000" to "2 s", "5000" to "5 s"),
            selected = persisted.updateIntervalMs.toString(),
            onSelect = { vm.setUpdateInterval(it.toInt()); dialog = null },
            onDismiss = { dialog = null }
        )
        "accuracy" -> SelectionDialog(
            title = s.accuracy,
            options = listOf("3" to "3 m", "5" to "5 m", "10" to "10 m", "20" to "20 m"),
            selected = persisted.accuracyM.toInt().toString(),
            onSelect = { vm.setAccuracy(it.toFloat()); dialog = null },
            onDismiss = { dialog = null }
        )
    }
}
