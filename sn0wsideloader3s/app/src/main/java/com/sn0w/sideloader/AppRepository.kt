package com.sn0w.sideloader

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

object AppRepository {

    private const val CATEGORY_OCULUS_VR = "com.oculus.intent.category.VR"
    private const val CATEGORY_OPENXR_HMT = "org.khronos.openxr.intent.category.IMMERSIVE_HMT"

    fun loadInstalledApps(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val selfPkg = context.packageName

        val installedApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledApplications(
                PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
        }

        val results = mutableListOf<InstalledApp>()

        for (appInfo in installedApps) {
            val pkg = appInfo.packageName
            if (pkg == selfPkg) continue

            val launchIntent = resolveBestLaunchIntent(pm, pkg) ?: continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val installer = getInstallerSource(pm, pkg)
            val isVr = isVrPackage(pm, appInfo, launchIntent)

            val isMetaBuiltIn = pkg.startsWith("com.oculus.") ||
                pkg.startsWith("com.meta.") ||
                pkg.startsWith("com.facebook.") ||
                pkg.startsWith("com.android.") ||
                pkg == "android"

            // Sideloaded apps are non-system, non-Meta-OS apps not installed by Meta's OCMS store
            val isSideloaded = !isSystem && !isMetaBuiltIn && installer != "com.oculus.ocms"

            val label = try {
                pm.getApplicationLabel(appInfo).toString().ifBlank { pkg }
            } catch (_: Exception) {
                pkg
            }

            val versionName = try {
                val pInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                pInfo.versionName ?: "1.0"
            } catch (_: Exception) {
                "1.0"
            }

            val iconBitmap: ImageBitmap? = try {
                pm.getApplicationIcon(appInfo).toBitmap(width = 96, height = 96).asImageBitmap()
            } catch (_: Exception) {
                null
            }

            results.add(
                InstalledApp(
                    packageName = pkg,
                    originalName = label,
                    versionName = versionName,
                    isSystemApp = isSystem,
                    isSideloaded = isSideloaded,
                    isVrApp = isVr,
                    installerSource = installer ?: "adb / sideload",
                    icon = iconBitmap
                )
            )
        }

        return results.sortedBy { it.originalName.lowercase() }
    }

    fun launchApp(context: Context, packageName: String): Result<String> {
        return try {
            val pm = context.packageManager
            val intent = resolveBestLaunchIntent(pm, packageName)
                ?: return Result.failure(IllegalStateException("No launchable activity found for $packageName"))

            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            val target = intent.component?.flattenToShortString() ?: packageName
            Result.success(target)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openAppDetails(context: Context, packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun openAndroidSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun resolveBestLaunchIntent(pm: PackageManager, pkg: String): Intent? {
        // 1. Standard Android / Quest launcher intent
        pm.getLaunchIntentForPackage(pkg)?.let { return it }

        // 2. Quest VR-only apps declaring com.oculus.intent.category.VR
        queryCategoryIntent(pm, pkg, CATEGORY_OCULUS_VR)?.let { return it }

        // 3. OpenXR HMT apps
        queryCategoryIntent(pm, pkg, CATEGORY_OPENXR_HMT)?.let { return it }

        // 4. Leanback / TV-style sideloaded APKs
        pm.getLeanbackLaunchIntentForPackage(pkg)?.let { return it }

        return null
    }

    private fun queryCategoryIntent(pm: PackageManager, pkg: String, category: String): Intent? {
        val query = Intent(Intent.ACTION_MAIN).apply {
            addCategory(category)
            `package` = pkg
        }
        val matches = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(query, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(query, 0)
        }
        val activityInfo = matches.firstOrNull()?.activityInfo ?: return null
        return Intent(Intent.ACTION_MAIN).apply {
            addCategory(category)
            component = ComponentName(activityInfo.packageName, activityInfo.name)
        }
    }

    private fun isVrPackage(pm: PackageManager, appInfo: ApplicationInfo, resolvedIntent: Intent): Boolean {
        val cats = resolvedIntent.categories
        if (cats != null && (cats.contains(CATEGORY_OCULUS_VR) || cats.contains(CATEGORY_OPENXR_HMT))) {
            return true
        }
        if (queryCategoryIntent(pm, appInfo.packageName, CATEGORY_OCULUS_VR) != null) return true
        if (queryCategoryIntent(pm, appInfo.packageName, CATEGORY_OPENXR_HMT) != null) return true

        val meta = appInfo.metaData
        if (meta != null) {
            if (meta.containsKey("com.samsung.android.vr.application.mode")) return true
            if (meta.containsKey("com.oculus.vr.focusaware")) return true
            if (meta.containsKey("com.oculus.ossplash")) return true
        }
        return false
    }

    private fun getInstallerSource(pm: PackageManager, pkg: String): String? {
        return try {
            pm.getInstallSourceInfo(pkg).installingPackageName
        } catch (_: Exception) {
            null
        }
    }
}
