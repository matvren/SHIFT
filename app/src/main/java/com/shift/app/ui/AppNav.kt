package com.shift.app.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shift.app.ui.theme.ShiftTheme
import kotlinx.coroutines.delay

private val MAIN_ROUTES = setOf("home", "map", "quick", "move", "settings")

private data class Tab(val route: String, val icon: ImageVector, val labelOf: (UiStrings) -> String)

private val TABS = listOf(
    Tab("home", Icons.Rounded.Home) { it.navHome },
    Tab("map", Icons.Rounded.Map) { it.navMap },
    Tab("quick", Icons.Rounded.Explore) { it.navQuick },
    Tab("move", Icons.Rounded.Route) { it.navMove },
    Tab("settings", Icons.Rounded.Tune) { it.navSettings }
)

@Composable
fun ShiftBottomBar(current: String?, strings: UiStrings, onNavigate: (String) -> Unit) {
    // Floating pill bar, like the Mochy Music navbar.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TABS.forEach { tab ->
                    val selected = current == tab.route
                    Column(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
                                else Color.Transparent
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onNavigate(tab.route) }
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.labelOf(strings),
                            modifier = Modifier.size(20.dp),
                            tint = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            tab.labelOf(strings),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ShiftRoot(vm: ShiftViewModel = viewModel()) {
    val persisted by vm.persisted.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val strings = if (persisted.language == "ES") EsStrings else EnStrings
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { vm.startRealLocation() }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (needed.isNotEmpty()) {
            try {
                permLauncher.launch(needed.toTypedArray())
            } catch (_: Exception) {
            }
        }
        vm.startRealLocation()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.onAppResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            vm.refreshConfig()
        }
    }

    val dark = when (persisted.theme) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(LocalStrings provides strings) {
        ShiftTheme(mode = persisted.theme) {
            if (!loaded) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
            } else {
                val nav = rememberNavController()
                val backStack by nav.currentBackStackEntryAsState()
                val route = backStack?.destination?.route
                val snackbar = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    vm.messages.collect { snackbar.showSnackbar(it) }
                }

                val goTab: (String) -> Unit = { dest ->
                    nav.navigate(dest) {
                        popUpTo("home") { inclusive = false }
                        launchSingleTop = true
                    }
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(snackbar) { data ->
                            Snackbar(
                                snackbarData = data,
                                shape = RoundedCornerShape(14.dp),
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    bottomBar = {
                        if (route in MAIN_ROUTES) {
                            ShiftBottomBar(current = route, strings = strings, onNavigate = goTab)
                        }
                    }
                ) { inner ->
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(inner)
                            .dotGrid(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f))
                    ) {
                    NavHost(
                        navController = nav,
                        startDestination = if (persisted.onboarded) "home" else "onboarding",
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable("onboarding") {
                            OnboardingScreen(vm, firstLaunch = true) {
                                nav.navigate("home") {
                                    popUpTo("onboarding") { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                        composable("home") {
                            HomeScreen(
                                vm = vm,
                                onOpenMap = { goTab("map") },
                                onOpenQuick = { goTab("quick") },
                                onOpenRecents = { nav.navigate("recents") },
                                onOpenFavourites = { nav.navigate("favourites") },
                                onOpenSetup = { nav.navigate("setup") }
                            )
                        }
                        composable("map") {
                            MapScreen(
                                vm = vm,
                                onOpenSetup = { nav.navigate("setup") },
                                onPicked = { nav.popBackStack() }
                            )
                        }
                        composable("quick") { QuickLocationsScreen(vm) }
                        composable("move") {
                            MovementScreen(
                                vm = vm,
                                onPickOnMap = { nav.navigate("map") { launchSingleTop = true } },
                                onPreviewOnMap = { goTab("map") }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                vm = vm,
                                onOpenFavourites = { nav.navigate("favourites") },
                                onOpenRecents = { nav.navigate("recents") },
                                onOpenDiagnostics = { nav.navigate("diagnostics") },
                                onOpenBackground = { nav.navigate("background") },
                                onOpenPrivacy = { nav.navigate("privacy") },
                                onOpenAbout = { nav.navigate("about") },
                                onOpenSetup = { nav.navigate("setup") }
                            )
                        }
                        composable("favourites") {
                            FavouritesScreen(vm, onBack = { nav.popBackStack() }, onOpenMap = { goTab("map") })
                        }
                        composable("recents") {
                            RecentsScreen(vm, onBack = { nav.popBackStack() }, onOpenMap = { goTab("map") })
                        }
                        composable("diagnostics") {
                            DiagnosticsScreen(vm, onBack = { nav.popBackStack() })
                        }
                        composable("about") {
                            AboutScreen(onBack = { nav.popBackStack() })
                        }
                        composable("background") {
                            InfoScreen(
                                title = strings.backgroundOperation,
                                body = strings.backgroundBody,
                                onBack = { nav.popBackStack() },
                                extra = {
                                    Spacer(Modifier.height(14.dp))
                                    SecondaryButton(
                                        text = strings.batterySettings,
                                        onClick = { openBatterySettings(ctx) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    SecondaryButton(
                                        text = strings.systemNotificationSettings,
                                        onClick = { openNotificationSettings(ctx) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            )
                        }
                        composable("privacy") {
                            InfoScreen(
                                title = strings.privacy,
                                body = strings.privacyBody,
                                onBack = { nav.popBackStack() }
                            )
                        }
                        composable("setup") {
                            OnboardingScreen(vm, firstLaunch = false) { nav.popBackStack() }
                        }
                    }
                    }
                }
            }
        }
    }
}
