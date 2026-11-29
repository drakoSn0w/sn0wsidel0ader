package com.sn0w.sideloader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

data class ThemeConfig(
    val primaryHex: String = "#F8FAFC",
    val accentHex: String = "#DC2626",
    val enforceUniformColor: Boolean = true,
    val monochromeIcons: Boolean = false,
    val snowFxEnabled: Boolean = true,
    val gridColumns: Int = 4
)

data class AppOverride(
    val customName: String? = null,
    val pinned: Boolean = false,
    val hidden: Boolean = false,
    val customAccentHex: String? = null
)

data class LauncherConfig(
    val theme: ThemeConfig = ThemeConfig(),
    val overrides: Map<String, AppOverride> = emptyMap()
)

data class InstalledApp(
    val packageName: String,
    val originalName: String,
    val versionName: String,
    val isSystemApp: Boolean,
    val isSideloaded: Boolean,
    val isVrApp: Boolean,
    val installerSource: String,
    val icon: ImageBitmap? = null
)

enum class SidebarFilter(val label: String) {
    SIDELOADED("SIDELOADED"),
    ALL("ALL APPS"),
    VR("VR APPS"),
    TWO_D("2D APPS"),
    HIDDEN("HIDDEN")
}

fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        val cleaned = hex.trim().let { if (it.startsWith("#")) it else "#$it" }
        Color(android.graphics.Color.parseColor(cleaned))
    } catch (_: Exception) {
        fallback
    }
}

fun normalizeHex(input: String, fallback: String): String {
    val trimmed = input.trim().uppercase()
    val candidate = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
    return try {
        android.graphics.Color.parseColor(candidate)
        candidate
    } catch (_: Exception) {
        fallback
    }
}
