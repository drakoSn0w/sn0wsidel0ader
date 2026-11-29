package com.sn0w.sideloader

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val darkColors = darkColorScheme(
                background = Color(0xFF07090E),
                surface = Color(0xFF0E131D),
                primary = Color(0xFFDC2626),
                onBackground = Color(0xFFF8FAFC),
                onSurface = Color(0xFFF8FAFC)
            )
            MaterialTheme(colorScheme = darkColors) {
                Sn0wSidel0aderApp()
            }
        }
    }
}

private data class SnowFlake(
    val xFraction: Float,
    val yOffset: Float,
    val radius: Float,
    val speed: Float,
    val alpha: Float
)

@Composable
fun Sn0wSidel0aderApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var config by remember { mutableStateOf(ConfigStore.load(context)) }
    var installedApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var activeFilter by remember { mutableStateOf(SidebarFilter.SIDELOADED) }
    var searchQuery by remember { mutableStateOf("") }
    var consoleMessage by remember { mutableStateOf("READY // CLICK ANY APP FOR 1-CLICK NATIVE LAUNCH") }

    var editingApp by remember { mutableStateOf<InstalledApp?>(null) }
    var showThemeStudio by remember { mutableStateOf(false) }
    var showJsonViewer by remember { mutableStateOf(false) }

    var clockText by remember { mutableStateOf(currentTimeFormatted()) }
    var batteryPct by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }
    var wifiConnected by remember { mutableStateOf(true) }

    val primaryColor = remember(config.theme.primaryHex) {
        parseHexColor(config.theme.primaryHex, Color(0xFFF8FAFC))
    }
    val accentColor = remember(config.theme.accentHex) {
        parseHexColor(config.theme.accentHex, Color(0xFFDC2626))
    }

    fun persistConfig(updated: LauncherConfig) {
        config = updated
        scope.launch(Dispatchers.IO) {
            ConfigStore.save(context, updated)
        }
    }

    fun refreshApps() {
        scope.launch {
            isLoading = true
            val loaded = withContext(Dispatchers.IO) {
                AppRepository.loadInstalledApps(context)
            }
            installedApps = loaded
            isLoading = false
            val sideloadCount = loaded.count { it.isSideloaded }
            consoleMessage = "INDEXED // ${loaded.size} APPS TOTAL ($sideloadCount SIDELOADED)"
        }
    }

    LaunchedEffect(Unit) {
        refreshApps()
    }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = currentTimeFormatted()
            val (pct, charging) = readBatteryStatus(context)
            batteryPct = pct
            isCharging = charging
            wifiConnected = isWifiConnected(context)
            delay(10_000L)
        }
    }

    fun displayNameFor(app: InstalledApp): String {
        return config.overrides[app.packageName]?.customName?.takeIf { it.isNotBlank() }
            ?: app.originalName
    }

    fun isPinned(pkg: String): Boolean = config.overrides[pkg]?.pinned == true
    fun isHidden(pkg: String): Boolean = config.overrides[pkg]?.hidden == true

    fun togglePin(app: InstalledApp) {
        val current = config.overrides[app.packageName] ?: AppOverride()
        val nextPinned = !current.pinned
        val updatedOverrides = config.overrides.toMutableMap().apply {
            put(app.packageName, current.copy(pinned = nextPinned))
        }
        persistConfig(config.copy(overrides = updatedOverrides))
        consoleMessage = if (nextPinned) {
            "PINNED // ${displayNameFor(app).uppercase()} PROMOTED TO TOP BAY"
        } else {
            "UNPINNED // ${displayNameFor(app).uppercase()} REMOVED FROM TOP BAY"
        }
    }

    fun launchNative(app: InstalledApp) {
        val result = AppRepository.launchApp(context, app.packageName)
        consoleMessage = result.fold(
            onSuccess = { target -> "EXEC // am start -n $target [OK]" },
            onFailure = { err -> "ERR // ${err.message ?: "LAUNCH FAILED"}" }
        )
    }

    val visibleApps = remember(installedApps, config.overrides, activeFilter, searchQuery) {
        val query = searchQuery.trim().lowercase()
        installedApps.filter { app ->
            val hidden = config.overrides[app.packageName]?.hidden == true
            val matchesFilter = when (activeFilter) {
                SidebarFilter.SIDELOADED -> !hidden && app.isSideloaded
                SidebarFilter.ALL -> !hidden && !app.isSystemApp
                SidebarFilter.VR -> !hidden && app.isVrApp && !app.isSystemApp
                SidebarFilter.TWO_D -> !hidden && !app.isVrApp && !app.isSystemApp
                SidebarFilter.HIDDEN -> hidden
            }
            if (!matchesFilter) return@filter false
            if (query.isEmpty()) return@filter true
            val customName = config.overrides[app.packageName]?.customName.orEmpty()
            app.originalName.lowercase().contains(query) ||
                customName.lowercase().contains(query) ||
                app.packageName.lowercase().contains(query)
        }.sortedBy { displayNameFor(it).lowercase() }
    }

    val pinnedApps = remember(installedApps, config.overrides, activeFilter, searchQuery) {
        if (activeFilter == SidebarFilter.HIDDEN) {
            emptyList()
        } else {
            val query = searchQuery.trim().lowercase()
            installedApps.filter { app ->
                val ov = config.overrides[app.packageName]
                if (ov?.pinned != true || ov.hidden) return@filter false
                if (query.isEmpty()) return@filter true
                val customName = ov.customName.orEmpty()
                app.originalName.lowercase().contains(query) ||
                    customName.lowercase().contains(query) ||
                    app.packageName.lowercase().contains(query)
            }.sortedBy { displayNameFor(it).lowercase() }
        }
    }

    val unpinnedVisibleApps = remember(visibleApps, pinnedApps, activeFilter) {
        if (activeFilter == SidebarFilter.HIDDEN) {
            visibleApps
        } else {
            val pinnedPkgs = pinnedApps.map { it.packageName }.toSet()
            visibleApps.filterNot { it.packageName in pinnedPkgs }
        }
    }

    val counts = remember(installedApps, config.overrides) {
        mapOf(
            SidebarFilter.SIDELOADED to installedApps.count { !isHidden(it.packageName) && it.isSideloaded },
            SidebarFilter.ALL to installedApps.count { !isHidden(it.packageName) && !it.isSystemApp },
            SidebarFilter.VR to installedApps.count { !isHidden(it.packageName) && it.isVrApp && !it.isSystemApp },
            SidebarFilter.TWO_D to installedApps.count { !isHidden(it.packageName) && !it.isVrApp && !it.isSystemApp },
            SidebarFilter.HIDDEN to installedApps.count { isHidden(it.packageName) }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF06080D), Color(0xFF0B0F18), Color(0xFF07090E))
                )
            )
    ) {
        if (config.theme.snowFxEnabled) {
            SnowfallOverlay(snowColor = primaryColor)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            TopTelemetryBar(
                primaryColor = primaryColor,
                accentColor = accentColor,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                clockText = clockText,
                batteryPct = batteryPct,
                isCharging = isCharging,
                wifiConnected = wifiConnected,
                onRefresh = { refreshApps() },
                onOpenSettings = { AppRepository.openAndroidSettings(context) }
            )

            HorizontalDivider(color = accentColor.copy(alpha = 0.35f), thickness = 1.dp)

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                SidebarNavigation(
                    activeFilter = activeFilter,
                    counts = counts,
                    primaryColor = primaryColor,
                    accentColor = accentColor,
                    onSelectFilter = { activeFilter = it },
                    onOpenThemeStudio = { showThemeStudio = true },
                    onOpenJsonViewer = { showJsonViewer = true }
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    if (isLoading) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = accentColor, strokeWidth = 3.dp)
                            Text(
                                text = "SCANNING PACKAGES...",
                                color = primaryColor.copy(alpha = 0.8f),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                letterSpacing = 1.5.sp
                            )
                        }
                    } else if (pinnedApps.isEmpty() && unpinnedVisibleApps.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = null,
                                tint = accentColor.copy(alpha = 0.7f),
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "NO APPS MATCH THIS FILTER",
                                color = primaryColor,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = if (activeFilter == SidebarFilter.SIDELOADED) {
                                    "Try switching to ALL APPS on the left, or sideload an APK via VR CyberDeck."
                                } else {
                                    "Clear your search or choose another category."
                                },
                                color = primaryColor.copy(alpha = 0.6f),
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(config.theme.gridColumns),
                            contentPadding = PaddingValues(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // Dedicated PINNED // QUICK LAUNCH Top Bay
                            if (pinnedApps.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    SectionHeader(
                                        title = "PINNED // QUICK LAUNCH",
                                        count = pinnedApps.size,
                                        primaryColor = primaryColor,
                                        accentColor = accentColor,
                                        isPinnedHeader = true
                                    )
                                }

                                items(pinnedApps, key = { "pin_${it.packageName}" }) { app ->
                                    val ov = config.overrides[app.packageName]
                                    val cardColor = if (config.theme.enforceUniformColor) {
                                        primaryColor
                                    } else {
                                        ov?.customAccentHex?.let { parseHexColor(it, primaryColor) } ?: primaryColor
                                    }
                                    AppLauncherCard(
                                        app = app,
                                        displayName = displayNameFor(app),
                                        cardColor = cardColor,
                                        accentColor = accentColor,
                                        isPinned = true,
                                        monochromeIcon = config.theme.monochromeIcons,
                                        onLaunch = { launchNative(app) },
                                        onTogglePin = { togglePin(app) },
                                        onEdit = { editingApp = app }
                                    )
                                }

                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        color = accentColor.copy(alpha = 0.45f),
                                        thickness = 1.dp
                                    )
                                }
                            }

                            // Main Filtered App Grid
                            if (unpinnedVisibleApps.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    SectionHeader(
                                        title = "${activeFilter.label} // DIRECTORY",
                                        count = unpinnedVisibleApps.size,
                                        primaryColor = primaryColor,
                                        accentColor = accentColor,
                                        isPinnedHeader = false
                                    )
                                }

                                items(unpinnedVisibleApps, key = { it.packageName }) { app ->
                                    val ov = config.overrides[app.packageName]
                                    val cardColor = if (config.theme.enforceUniformColor) {
                                        primaryColor
                                    } else {
                                        ov?.customAccentHex?.let { parseHexColor(it, primaryColor) } ?: primaryColor
                                    }
                                    AppLauncherCard(
                                        app = app,
                                        displayName = displayNameFor(app),
                                        cardColor = cardColor,
                                        accentColor = accentColor,
                                        isPinned = isPinned(app.packageName),
                                        monochromeIcon = config.theme.monochromeIcons,
                                        onLaunch = { launchNative(app) },
                                        onTogglePin = { togglePin(app) },
                                        onEdit = { editingApp = app }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Execution Console Bar
            ConsoleFooterBar(
                message = consoleMessage,
                primaryColor = primaryColor,
                accentColor = accentColor
            )
        }
    }

    // Edit Properties Modal
    editingApp?.let { app ->
        EditAppDialog(
            app = app,
            override = config.overrides[app.packageName] ?: AppOverride(),
            theme = config.theme,
            primaryColor = primaryColor,
            accentColor = accentColor,
            onDismiss = { editingApp = null },
            onSave = { updatedOverride ->
                val updatedMap = config.overrides.toMutableMap().apply {
                    put(app.packageName, updatedOverride)
                }
                persistConfig(config.copy(overrides = updatedMap))
                consoleMessage = "UPDATED // ${(updatedOverride.customName ?: app.originalName).uppercase()} SAVED"
                editingApp = null
            },
            onOpenSystemInfo = {
                AppRepository.openAppDetails(context, app.packageName)
            }
        )
    }

    // Theme Studio Modal
    if (showThemeStudio) {
        ThemeStudioDialog(
            theme = config.theme,
            primaryColor = primaryColor,
            accentColor = accentColor,
            onDismiss = { showThemeStudio = false },
            onUpdateTheme = { updatedTheme ->
                persistConfig(config.copy(theme = updatedTheme))
                consoleMessage = "THEME // PRIMARY ${updatedTheme.primaryHex} | ACCENT ${updatedTheme.accentHex}"
            }
        )
    }

    // Live JSON Config Modal
    if (showJsonViewer) {
        JsonConfigDialog(
            jsonText = ConfigStore.toPrettyJson(config),
            primaryColor = primaryColor,
            accentColor = accentColor,
            onDismiss = { showJsonViewer = false },
            onCopied = {
                consoleMessage = "EXPORT // sn0w_config.json COPIED TO CLIPBOARD"
            }
        )
    }
}

@Composable
private fun SnowfallOverlay(snowColor: Color) {
    val flakes = remember {
        val rng = Random(2026)
        List(45) {
            SnowFlake(
                xFraction = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                radius = 1.2f + rng.nextFloat() * 2.4f,
                speed = 0.25f + rng.nextFloat() * 0.75f,
                alpha = 0.08f + rng.nextFloat() * 0.22f
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "snowfall")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snowProgress"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        flakes.forEach { flake ->
            val y = ((flake.yOffset + progress * flake.speed) % 1f) * h
            val drift = kotlin.math.sin((y / 90f) + flake.xFraction * 6f) * 10f
            val x = (flake.xFraction * w + drift).coerceIn(0f, w)
            drawCircle(
                color = snowColor.copy(alpha = flake.alpha),
                radius = flake.radius,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun TopTelemetryBar(
    primaryColor: Color,
    accentColor: Color,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    clockText: String,
    batteryPct: Int,
    isCharging: Boolean,
    wifiConnected: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xCC0A0E17))
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Identity
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AcUnit,
                    contentDescription = "sn0w sidel0ader",
                    tint = primaryColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column {
                Text(
                    text = "sn0w sidel0ader",
                    color = primaryColor,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    letterSpacing = 0.8.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = dotAlpha))
                    )
                    Text(
                        text = "DEV MODE // QUEST 3S",
                        color = accentColor,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        // Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    text = "Filter apps or package ID...",
                    color = primaryColor.copy(alpha = 0.45f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = primaryColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentColor,
                unfocusedBorderColor = primaryColor.copy(alpha = 0.22f),
                focusedTextColor = primaryColor,
                unfocusedTextColor = primaryColor,
                cursorColor = accentColor,
                focusedContainerColor = Color(0xFF0E1420),
                unfocusedContainerColor = Color(0xFF0B101A)
            ),
            modifier = Modifier
                .weight(1f)
        )

        // Utility Buttons + Headset Telemetry
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF121826))
                    .border(1.dp, primaryColor.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh Apps",
                    tint = primaryColor,
                    modifier = Modifier.size(19.dp)
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF121826))
                    .border(1.dp, primaryColor.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Android Settings",
                    tint = primaryColor,
                    modifier = Modifier.size(19.dp)
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF101624))
                    .border(1.dp, primaryColor.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = clockText,
                    color = primaryColor,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Icon(
                    imageVector = if (wifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = "Wi-Fi",
                    tint = if (wifiConnected) primaryColor else accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = "Battery",
                        tint = if (batteryPct <= 20) accentColor else primaryColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$batteryPct%",
                        color = if (batteryPct <= 20) accentColor else primaryColor,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SidebarNavigation(
    activeFilter: SidebarFilter,
    counts: Map<SidebarFilter, Int>,
    primaryColor: Color,
    accentColor: Color,
    onSelectFilter: (SidebarFilter) -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenJsonViewer: () -> Unit
) {
    val filterIcons = mapOf(
        SidebarFilter.SIDELOADED to Icons.Rounded.Terminal,
        SidebarFilter.ALL to Icons.Rounded.Apps,
        SidebarFilter.VR to Icons.Rounded.ViewInAr,
        SidebarFilter.TWO_D to Icons.Rounded.Window,
        SidebarFilter.HIDDEN to Icons.Rounded.VisibilityOff
    )

    Column(
        modifier = Modifier
            .width(210.dp)
            .fillMaxHeight()
            .background(Color(0xD90A0E17))
            .border(BorderStroke(1.dp, primaryColor.copy(alpha = 0.1f)))
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "LIBRARIES",
                color = primaryColor.copy(alpha = 0.45f),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 1.5.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )

            SidebarFilter.entries.forEach { filter ->
                val selected = filter == activeFilter
                val count = counts[filter] ?: 0
                SidebarItemButton(
                    label = filter.label,
                    count = count,
                    icon = filterIcons[filter] ?: Icons.Rounded.Apps,
                    selected = selected,
                    primaryColor = primaryColor,
                    accentColor = accentColor,
                    onClick = { onSelectFilter(filter) }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HorizontalDivider(color = primaryColor.copy(alpha = 0.14f))

            Button(
                onClick = onOpenThemeStudio,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "THEME STUDIO",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            OutlinedButton(
                onClick = onOpenJsonViewer,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.3f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "sn0w_config.json",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun SidebarItemButton(
    label: String,
    count: Int,
    icon: ImageVector,
    selected: Boolean,
    primaryColor: Color,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accentColor.copy(alpha = 0.16f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) accentColor.copy(alpha = 0.85f) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accentColor else primaryColor.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = if (selected) primaryColor else primaryColor.copy(alpha = 0.78f),
                fontFamily = FontFamily.Monospace,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp
            )
        }
        Text(
            text = count.toString(),
            color = if (selected) accentColor else primaryColor.copy(alpha = 0.5f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    primaryColor: Color,
    accentColor: Color,
    isPinnedHeader: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (isPinnedHeader) accentColor else primaryColor.copy(alpha = 0.7f))
        )
        Text(
            text = title,
            color = if (isPinnedHeader) primaryColor else primaryColor.copy(alpha = 0.85f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 1.4.sp
        )
        Text(
            text = "[$count]",
            color = if (isPinnedHeader) accentColor else primaryColor.copy(alpha = 0.5f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun AppLauncherCard(
    app: InstalledApp,
    displayName: String,
    cardColor: Color,
    accentColor: Color,
    isPinned: Boolean,
    monochromeIcon: Boolean,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(136.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onLaunch),
        color = Color(0xE6101622),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isPinned) 1.5.dp else 1.dp,
            color = if (isPinned) accentColor.copy(alpha = 0.85f) else cardColor.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // App Icon Frame
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cardColor.copy(alpha = 0.08f))
                        .border(1.dp, cardColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (app.icon != null) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = displayName,
                            colorFilter = if (monochromeIcon) ColorFilter.tint(cardColor) else null,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = displayName,
                            tint = cardColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Quick Pin + Edit Controls
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pin",
                            tint = if (isPinned) accentColor else cardColor.copy(alpha = 0.45f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Edit Properties",
                            tint = cardColor.copy(alpha = 0.72f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = displayName,
                    color = cardColor,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = app.packageName,
                        color = cardColor.copy(alpha = 0.48f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = buildString {
                            append(if (app.isVrApp) "VR" else "2D")
                            if (app.isSideloaded) append("·SL")
                        },
                        color = if (isPinned) accentColor else cardColor.copy(alpha = 0.85f),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isPinned) accentColor.copy(alpha = 0.16f)
                                else cardColor.copy(alpha = 0.12f)
                            )
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsoleFooterBar(
    message: String,
    primaryColor: Color,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xE6080B12))
            .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = ">",
                color = accentColor,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Text(
                text = message,
                color = primaryColor.copy(alpha = 0.85f),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "v1.0 // NATIVE INTENT ENGINE",
            color = primaryColor.copy(alpha = 0.4f),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun EditAppDialog(
    app: InstalledApp,
    override: AppOverride,
    theme: ThemeConfig,
    primaryColor: Color,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (AppOverride) -> Unit,
    onOpenSystemInfo: () -> Unit
) {
    var nameInput by remember { mutableStateOf(override.customName ?: app.originalName) }
    var pinned by remember { mutableStateOf(override.pinned) }
    var hidden by remember { mutableStateOf(override.hidden) }
    var customHex by remember { mutableStateOf(override.customAccentHex ?: theme.primaryHex) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0E131E),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EDIT PROPERTIES",
                        color = primaryColor,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.sp
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = primaryColor)
                    }
                }

                // Package Info Summary
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF090D16))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = app.packageName,
                        color = primaryColor.copy(alpha = 0.85f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Original: ${app.originalName}  •  v${app.versionName}  •  Src: ${app.installerSource}",
                        color = primaryColor.copy(alpha = 0.55f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Display Name", color = primaryColor.copy(alpha = 0.7f)) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { nameInput = app.originalName }) {
                            Icon(
                                Icons.Rounded.RestartAlt,
                                contentDescription = "Reset Name",
                                tint = accentColor
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = primaryColor.copy(alpha = 0.3f),
                        focusedTextColor = primaryColor,
                        unfocusedTextColor = primaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                ToggleRow(
                    title = "Pin to Top Bay",
                    subtitle = "Show in PINNED // QUICK LAUNCH above main grid",
                    checked = pinned,
                    primaryColor = primaryColor,
                    accentColor = accentColor,
                    onCheckedChange = { pinned = it }
                )

                ToggleRow(
                    title = "Hide from Launcher",
                    subtitle = "Move out of main grids into HIDDEN tab",
                    checked = hidden,
                    primaryColor = primaryColor,
                    accentColor = accentColor,
                    onCheckedChange = { hidden = it }
                )

                if (!theme.enforceUniformColor) {
                    OutlinedTextField(
                        value = customHex,
                        onValueChange = { customHex = it },
                        label = { Text("Per-App Hex Color", color = primaryColor.copy(alpha = 0.7f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = primaryColor.copy(alpha = 0.3f),
                            focusedTextColor = primaryColor,
                            unfocusedTextColor = primaryColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "COLOR LOCKED // Uniform App Color is ON in Theme Studio (${theme.primaryHex}).",
                        color = primaryColor.copy(alpha = 0.55f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onOpenSystemInfo,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.3f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("APP INFO", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            val cleanName = nameInput.trim().takeIf { it.isNotEmpty() && it != app.originalName }
                            val cleanHex = if (!theme.enforceUniformColor) {
                                normalizeHex(customHex, theme.primaryHex)
                            } else {
                                override.customAccentHex
                            }
                            onSave(
                                AppOverride(
                                    customName = cleanName,
                                    pinned = pinned,
                                    hidden = hidden,
                                    customAccentHex = cleanHex
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White)
                    ) {
                        Text("SAVE CHANGES", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeStudioDialog(
    theme: ThemeConfig,
    primaryColor: Color,
    accentColor: Color,
    onDismiss: () -> Unit,
    onUpdateTheme: (ThemeConfig) -> Unit
) {
    var primaryHexInput by remember(theme.primaryHex) { mutableStateOf(theme.primaryHex) }
    var accentHexInput by remember(theme.accentHex) { mutableStateOf(theme.accentHex) }

    val primaryPresets = listOf("#F8FAFC", "#E2E8F0", "#CBD5E1", "#E0F2FE", "#FEF3C7")
    val accentPresets = listOf("#DC2626", "#EF4444", "#B91C1C", "#38BDF8", "#10B981")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0E131E),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.8f)),
            modifier = Modifier
                .width(560.dp)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "THEME STUDIO // CYBER SNOW",
                        color = primaryColor,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.sp
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = primaryColor)
                    }
                }

                // Primary Color Swatches
                ColorPresetSection(
                    title = "PRIMARY APP COLOR (SNOW)",
                    presets = primaryPresets,
                    currentHex = primaryHexInput,
                    primaryColor = primaryColor,
                    accentColor = accentColor,
                    onHexInputChange = {
                        primaryHexInput = it
                        val valid = normalizeHex(it, "")
                        if (valid.isNotEmpty()) onUpdateTheme(theme.copy(primaryHex = valid))
                    },
                    onSelectPreset = { hex ->
                        primaryHexInput = hex
                        onUpdateTheme(theme.copy(primaryHex = hex))
                    }
                )

                // Accent Color Swatches
                ColorPresetSection(
                    title = "TACTICAL ACCENT COLOR (CRIMSON)",
                    presets = accentPresets,
                    currentHex = accentHexInput,
                    primaryColor = primaryColor,
                    accentColor = accentColor,
                    onHexInputChange = {
                        accentHexInput = it
                        val valid = normalizeHex(it, "")
                        if (valid.isNotEmpty()) onUpdateTheme(theme.copy(accentHex = valid))
                    },
                    onSelectPreset = { hex ->
                        accentHexInput = hex
                        onUpdateTheme(theme.copy(accentHex = hex))
                    }
                )

                HorizontalDivider(color = primaryColor.copy(alpha = 0.14f))

                ToggleRow(
                    title = "Enforce Uniform App Color",
                    subtitle = "Lock every app card uniformly to the Primary Snow color",
                    checked = theme.enforceUniformColor,
                    primaryColor = primaryColor,
                    accentColor = accentColor,
                    onCheckedChange = { onUpdateTheme(theme.copy(enforceUniformColor = it)) }
                )

                ToggleRow(
                    title = "Monochrome Snow Icons",
                    subtitle = "Tint app icons to match your uniform Primary color",
                    checked = theme.monochromeIcons,
                    primaryColor = primaryColor,
                    accentColor = accentColor,
                    onCheckedChange = { onUpdateTheme(theme.copy(monochromeIcons = it)) }
                )

                ToggleRow(
                    title = "Snowfall FX Overlay",
                    subtitle = "Subtle drifting snow particles behind the dark glass UI",
                    checked = theme.snowFxEnabled,
                    primaryColor = primaryColor,
                    accentColor = accentColor,
                    onCheckedChange = { onUpdateTheme(theme.copy(snowFxEnabled = it)) }
                )

                // Grid Column Density
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Grid Density",
                            color = primaryColor,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Cards per row in the Quest panel",
                            color = primaryColor.copy(alpha = 0.55f),
                            fontSize = 11.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 4, 5).forEach { cols ->
                            val active = theme.gridColumns == cols
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) accentColor else Color(0xFF151C2B))
                                    .border(
                                        1.dp,
                                        if (active) accentColor else primaryColor.copy(alpha = 0.25f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onUpdateTheme(theme.copy(gridColumns = cols)) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "${cols}x",
                                    color = if (active) Color.White else primaryColor,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = {
                            val defaults = ThemeConfig()
                            primaryHexInput = defaults.primaryHex
                            accentHexInput = defaults.accentHex
                            onUpdateTheme(defaults)
                        },
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.3f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor)
                    ) {
                        Text("RESET SNOW + CRIMSON", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White)
                    ) {
                        Text("DONE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorPresetSection(
    title: String,
    presets: List<String>,
    currentHex: String,
    primaryColor: Color,
    accentColor: Color,
    onHexInputChange: (String) -> Unit,
    onSelectPreset: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            color = primaryColor.copy(alpha = 0.7f),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            letterSpacing = 1.sp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            presets.forEach { hex ->
                val swatchColor = parseHexColor(hex, primaryColor)
                val selected = currentHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) accentColor else Color.White.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                        .clickable { onSelectPreset(hex) }
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            OutlinedTextField(
                value = currentHex,
                onValueChange = onHexInputChange,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = primaryColor.copy(alpha = 0.28f),
                    focusedTextColor = primaryColor,
                    unfocusedTextColor = primaryColor
                ),
                modifier = Modifier
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    primaryColor: Color,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = primaryColor,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp
            )
            Text(
                text = subtitle,
                color = primaryColor.copy(alpha = 0.55f),
                fontSize = 11.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accentColor,
                uncheckedThumbColor = primaryColor.copy(alpha = 0.7f),
                uncheckedTrackColor = Color(0xFF1A2234)
            )
        )
    }
}

@Composable
private fun JsonConfigDialog(
    jsonText: String,
    primaryColor: Color,
    accentColor: Color,
    onDismiss: () -> Unit,
    onCopied: () -> Unit
) {
    val clipboard = LocalClipboardManager.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0E131E),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.75f)),
            modifier = Modifier
                .width(560.dp)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "sn0w_config.json",
                        color = primaryColor,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = primaryColor)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF070A10))
                        .border(1.dp, primaryColor.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = jsonText,
                        color = primaryColor.copy(alpha = 0.9f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(jsonText))
                            onCopied()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("COPY JSON", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

private fun currentTimeFormatted(): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}

private fun readBatteryStatus(context: Context): Pair<Int, Boolean> {
    return try {
        val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val chargeState = status?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = chargeState == BatteryManager.BATTERY_STATUS_CHARGING ||
            chargeState == BatteryManager.BATTERY_STATUS_FULL
        pct to charging
    } catch (_: Exception) {
        100 to false
    }
}

private fun isWifiConnected(context: Context): Boolean {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    } catch (_: Exception) {
        false
    }
}
