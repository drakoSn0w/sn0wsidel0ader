package com.sn0w.sideloader

import android.content.Context
import org.json.JSONObject
import java.io.File

object ConfigStore {
    private const val FILE_NAME = "sn0w_config.json"

    fun load(context: Context): LauncherConfig {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return LauncherConfig()

        return try {
            val root = JSONObject(file.readText())
            val themeJson = root.optJSONObject("theme") ?: JSONObject()
            val theme = ThemeConfig(
                primaryHex = themeJson.optString("primaryHex", "#F8FAFC"),
                accentHex = themeJson.optString("accentHex", "#DC2626"),
                enforceUniformColor = themeJson.optBoolean("enforceUniformColor", true),
                monochromeIcons = themeJson.optBoolean("monochromeIcons", false),
                snowFxEnabled = themeJson.optBoolean("snowFxEnabled", true),
                gridColumns = themeJson.optInt("gridColumns", 4).coerceIn(3, 5)
            )

            val overridesMap = mutableMapOf<String, AppOverride>()
            val overridesJson = root.optJSONObject("overrides")
            if (overridesJson != null) {
                val keys = overridesJson.keys()
                while (keys.hasNext()) {
                    val pkg = keys.next()
                    val obj = overridesJson.optJSONObject(pkg) ?: continue
                    val rawName = obj.optString("customName", "").ifBlank { null }
                    val rawHex = obj.optString("customAccentHex", "").ifBlank { null }
                    overridesMap[pkg] = AppOverride(
                        customName = rawName,
                        pinned = obj.optBoolean("pinned", false),
                        hidden = obj.optBoolean("hidden", false),
                        customAccentHex = rawHex
                    )
                }
            }
            LauncherConfig(theme = theme, overrides = overridesMap)
        } catch (_: Exception) {
            LauncherConfig()
        }
    }

    fun save(context: Context, config: LauncherConfig) {
        try {
            val file = File(context.filesDir, FILE_NAME)
            file.writeText(toPrettyJson(config))
        } catch (_: Exception) {
            // Keep UI responsive even if storage write fails
        }
    }

    fun toPrettyJson(config: LauncherConfig): String {
        val root = JSONObject()
        root.put("launcher", "sn0w sidel0ader")
        root.put("schemaVersion", 2)

        val themeJson = JSONObject().apply {
            put("primaryHex", config.theme.primaryHex)
            put("accentHex", config.theme.accentHex)
            put("enforceUniformColor", config.theme.enforceUniformColor)
            put("monochromeIcons", config.theme.monochromeIcons)
            put("snowFxEnabled", config.theme.snowFxEnabled)
            put("gridColumns", config.theme.gridColumns)
        }
        root.put("theme", themeJson)

        val overridesJson = JSONObject()
        config.overrides.toSortedMap().forEach { (pkg, ov) ->
            val hasCustomData = ov.customName != null || ov.pinned || ov.hidden || ov.customAccentHex != null
            if (hasCustomData) {
                val item = JSONObject().apply {
                    if (ov.customName != null) put("customName", ov.customName)
                    put("pinned", ov.pinned)
                    put("hidden", ov.hidden)
                    if (ov.customAccentHex != null) put("customAccentHex", ov.customAccentHex)
                }
                overridesJson.put(pkg, item)
            }
        }
        root.put("overrides", overridesJson)

        return root.toString(2)
    }
}
