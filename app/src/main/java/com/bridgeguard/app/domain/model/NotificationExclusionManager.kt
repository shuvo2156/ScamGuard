package com.bridgeguard.app.domain.model

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.bridgeguard.app.backup.GoogleCloudBackupManager
import java.util.Locale

data class InstalledAppEntry(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val isCameraOrMonitor: Boolean,
    val isRecentlyObserved: Boolean,
    val isExcluded: Boolean
)

/**
 * Manages the user's app exclusion list (allowlist) for [BridgeGuardNotificationListenerService].
 *
 * Notifications from excluded packages (such as camera apps, baby/home security monitors,
 * fitness trackers, or trusted system tools) are completely skipped before any scam
 * detection, recording, or alerting runs.
 */
object NotificationExclusionManager {
    private const val PREFS_NAME = "bridgeguard_exclusion_prefs"
    private const val KEY_EXCLUDED_PACKAGES = "excluded_notification_packages"
    private const val KEY_OBSERVED_PACKAGES = "observed_notification_packages"

    private val cameraMonitorKeywords = listOf(
        "camera", "cam", "cctv", "monitor", "tapo", "ezviz", "arlo", "ring",
        "nest", "wyze", "reolink", "imou", "hikvision", "dahua", "eufy",
        "gopro", "dji", "recorder", "baby", "homecam", "nvr", "dvr", "ipcam",
        "webcam", "smartthings", "tuya", "mihome", "xiaomi.smarthome"
    )

    fun isAppExcluded(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(KEY_EXCLUDED_PACKAGES, emptySet()) ?: emptySet()
        return packageName in set
    }

    fun getExcludedPackages(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return HashSet(prefs.getStringSet(KEY_EXCLUDED_PACKAGES, emptySet()) ?: emptySet())
    }

    fun setExcludedPackages(context: Context, packages: Set<String>) {
        val cleaned = packages.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_EXCLUDED_PACKAGES, HashSet(cleaned)).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
    }

    fun setAppExcluded(context: Context, packageName: String, excluded: Boolean) {
        val clean = packageName.trim()
        if (clean.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = HashSet(prefs.getStringSet(KEY_EXCLUDED_PACKAGES, emptySet()) ?: emptySet())
        if (excluded) {
            updated.add(clean)
        } else {
            updated.remove(clean)
        }
        prefs.edit().putStringSet(KEY_EXCLUDED_PACKAGES, updated).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
    }

    fun toggleAppExclusion(context: Context, packageName: String): Boolean {
        val next = !isAppExcluded(context, packageName)
        setAppExcluded(context, packageName, next)
        return next
    }

    /**
     * Remembers packages that have posted notifications so even background/monitoring
     * apps without launcher icons show up prominently in the exclusion selector.
     */
    fun recordObservedApp(context: Context, packageName: String, displayName: String) {
        if (packageName.isBlank() || packageName == context.packageName) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = HashSet(prefs.getStringSet(KEY_OBSERVED_PACKAGES, emptySet()) ?: emptySet())
        val safeName = displayName.replace("|", " ").trim().ifBlank { packageName }
        existing.removeAll { it.startsWith("$packageName|") }
        existing.add("$packageName|$safeName")
        if (existing.size > 80) {
            val trimmed = existing.take(80).toSet()
            prefs.edit().putStringSet(KEY_OBSERVED_PACKAGES, trimmed).apply()
        } else {
            prefs.edit().putStringSet(KEY_OBSERVED_PACKAGES, existing).apply()
        }
    }

    fun getObservedAppNames(context: Context): Map<String, String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getStringSet(KEY_OBSERVED_PACKAGES, emptySet()) ?: emptySet()
        val map = LinkedHashMap<String, String>()
        for (entry in raw) {
            val idx = entry.indexOf('|')
            if (idx > 0) {
                map[entry.substring(0, idx)] = entry.substring(idx + 1)
            }
        }
        return map
    }

    fun isLikelyCameraOrMonitorApp(packageName: String, appName: String): Boolean {
        val hay = "${packageName.lowercase(Locale.ROOT)} ${appName.lowercase(Locale.ROOT)}"
        return cameraMonitorKeywords.any { hay.contains(it) }
    }

    fun loadSelectableApps(context: Context): List<InstalledAppEntry> {
        val pm = context.packageManager
        val excluded = getExcludedPackages(context)
        val observed = getObservedAppNames(context)
        val entriesByPkg = LinkedHashMap<String, InstalledAppEntry>()

        val installed = runCatching {
            @Suppress("DEPRECATION")
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
        }.getOrDefault(emptyList())

        for (appInfo in installed) {
            val pkg = appInfo.packageName ?: continue
            if (pkg == context.packageName) continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrNull()?.takeIf { it.isNotBlank() }
                ?: observed[pkg]
                ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            val isCamMon = isLikelyCameraOrMonitorApp(pkg, label)
            val isObs = observed.containsKey(pkg)
            val isExcl = excluded.contains(pkg)
            // Keep all user-installed apps, camera/monitor apps, recently observed apps, or already excluded apps
            if (!isSystem || isCamMon || isObs || isExcl) {
                entriesByPkg[pkg] = InstalledAppEntry(
                    packageName = pkg,
                    appName = label,
                    isSystemApp = isSystem,
                    isCameraOrMonitor = isCamMon,
                    isRecentlyObserved = isObs,
                    isExcluded = isExcl
                )
            }
        }

        // Also include any manually excluded or recently observed package not returned by PackageManager
        for ((pkg, label) in observed) {
            if (!entriesByPkg.containsKey(pkg)) {
                entriesByPkg[pkg] = InstalledAppEntry(
                    packageName = pkg,
                    appName = label,
                    isSystemApp = false,
                    isCameraOrMonitor = isLikelyCameraOrMonitorApp(pkg, label),
                    isRecentlyObserved = true,
                    isExcluded = excluded.contains(pkg)
                )
            }
        }
        for (pkg in excluded) {
            if (!entriesByPkg.containsKey(pkg)) {
                val fallbackName = pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
                entriesByPkg[pkg] = InstalledAppEntry(
                    packageName = pkg,
                    appName = fallbackName,
                    isSystemApp = false,
                    isCameraOrMonitor = isLikelyCameraOrMonitorApp(pkg, fallbackName),
                    isRecentlyObserved = observed.containsKey(pkg),
                    isExcluded = true
                )
            }
        }

        return entriesByPkg.values.sortedWith(
            compareByDescending<InstalledAppEntry> { it.isExcluded }
                .thenByDescending { it.isCameraOrMonitor }
                .thenByDescending { it.isRecentlyObserved }
                .thenBy { it.appName.lowercase(Locale.ROOT) }
        )
    }
}
