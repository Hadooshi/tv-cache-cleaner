package com.hadooshi.tvcachecleaner.core

import android.Manifest
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.Settings
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface

data class TvCapabilities(
    val appDetailsSupported: Boolean,
    val manageAppsSupported: Boolean,
    val usageAccessSupported: Boolean,
    val accessibilitySupported: Boolean,
    val systemCleanerPackage: String?,
    val customRomAppActivity: String?
)

object StorageAndCacheManager {

    private const val BACKUP_FOLDER_NAME = "TV_Cache_Cleaner_Backups"

    // Generic lookup across common Android TV vendor Settings / System Cleaner packages
    private val knownCustomSettingsPackages = listOf(
        "com.kgzn.setting",
        "com.android.tv.settings",
        "com.xiaomi.mitv.settings",
        "com.tcl.settings"
    )

    private val knownSystemCleanerPackages = listOf(
        "ir.huma.taskmanager",
        "com.miui.tv.cleaner",
        "com.xiaomi.mitv.tvmanager",
        "com.tcl.cleaner",
        "com.android.tv.cleaner"
    )

    fun hasUsageStatsPermission(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            @Suppress("DEPRECATION")
            val mode = appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    fun hasStoragePermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Environment.isExternalStorageManager()
            } catch (_: Exception) {
                false
            }
        } else {
            try {
                context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                    PackageManager.PERMISSION_GRANTED
            } catch (_: Exception) {
                false
            }
        }
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        return try {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            enabled.contains(context.packageName, ignoreCase = true)
        } catch (_: Exception) {
            false
        }
    }

    private fun getExportedActivities(pm: PackageManager, pkg: String): List<String> {
        return try {
            @Suppress("DEPRECATION")
            val pi = pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
            pi.activities
                ?.filter { it.exported && !it.name.isNullOrBlank() }
                ?.map { it.name }
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun isPackageLaunchableOrExported(pm: PackageManager, pkg: String): Boolean {
        return try {
            pm.getLaunchIntentForPackage(pkg) != null ||
                pm.getLeanbackLaunchIntentForPackage(pkg) != null ||
                getExportedActivities(pm, pkg).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    private fun resolves(pm: PackageManager, intent: Intent): Boolean {
        return try {
            intent.resolveActivity(pm) != null
        } catch (_: Exception) {
            false
        }
    }

    fun inspectTvCapabilities(context: Context): TvCapabilities {
        val pm = context.packageManager

        val detailsSupported = resolves(
            pm,
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        )
        val manageSupported = resolves(pm, Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)) ||
            resolves(pm, Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS))
        val usageSupported = resolves(pm, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        val accessSupported = resolves(pm, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

        var customActivity: String? = null
        if (!detailsSupported) {
            for (pkg in knownCustomSettingsPackages) {
                val exported = getExportedActivities(pm, pkg)
                val best = AccessibilityTextMatcher.findBestCustomRomAppActivity(exported)
                if (best != null) {
                    customActivity = "$pkg/$best"
                    break
                }
            }
        }

        val cleanerPkg = knownSystemCleanerPackages.firstOrNull { isPackageLaunchableOrExported(pm, it) }

        return TvCapabilities(
            appDetailsSupported = detailsSupported,
            manageAppsSupported = manageSupported,
            usageAccessSupported = usageSupported,
            accessibilitySupported = accessSupported,
            systemCleanerPackage = cleanerPkg,
            customRomAppActivity = customActivity
        )
    }

    private fun getRamInfo(context: Context): Pair<Long, Long> {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val total = mi.totalMem.coerceAtLeast(0L)
            val used = (total - mi.availMem).coerceAtLeast(0L)
            used to total
        } catch (_: Exception) {
            0L to 0L
        }
    }

    private fun getStorageStats(): Pair<Long, Long> {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            stat.availableBytes to stat.totalBytes
        } catch (_: Exception) {
            0L to 0L
        }
    }

    private fun getLocalIpAddress(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "—"
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val ip = addr.hostAddress
                        if (!ip.isNullOrBlank()) return ip
                    }
                }
            }
            "—"
        } catch (_: Exception) {
            "—"
        }
    }

    fun loadDeviceHardwareInfo(context: Context): DeviceHardwareInfo {
        val (ramUsed, ramTotal) = getRamInfo(context)
        val (free, total) = getStorageStats()
        val dm = context.resources.displayMetrics
        val abis = Build.SUPPORTED_ABIS?.joinToString(", ").orEmpty().ifEmpty { "Unknown" }

        return DeviceHardwareInfo(
            manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }.ifEmpty { "Unknown" },
            model = Build.MODEL.orEmpty().ifEmpty { "Android TV" },
            androidVersion = Build.VERSION.RELEASE.orEmpty().ifEmpty { "?" },
            sdkInt = Build.VERSION.SDK_INT,
            abis = abis,
            screenResolution = "${dm.widthPixels} × ${dm.heightPixels}",
            densityDpi = dm.densityDpi,
            ramUsedBytes = ramUsed,
            ramTotalBytes = ramTotal,
            storageFreeBytes = free,
            storageTotalBytes = total,
            localIpAddress = getLocalIpAddress()
        )
    }

    fun loadStorageOverview(
        context: Context,
        apps: List<AppCacheItem>,
        caps: TvCapabilities = inspectTvCapabilities(context)
    ): StorageSummary {
        val (free, total) = getStorageStats()
        val (ramUsed, ramTotal) = getRamInfo(context)

        var totalInternal = 0L
        var totalExternal = 0L
        for (app in apps) {
            if (app.internalCacheBytes > 0L) totalInternal += app.internalCacheBytes
            if (app.externalCacheBytes > 0L) totalExternal += app.externalCacheBytes
        }

        return StorageSummary(
            freeBytes = free,
            totalBytes = total,
            ramUsedBytes = ramUsed,
            ramTotalBytes = ramTotal,
            totalInternalCacheBytes = totalInternal,
            totalExternalCacheBytes = totalExternal,
            usageStatsGranted = hasUsageStatsPermission(context),
            storagePermissionGranted = hasStoragePermission(context),
            accessibilityEnabled = isAccessibilityServiceEnabled(context),
            appDetailsSupported = caps.appDetailsSupported,
            manageAppsSupported = caps.manageAppsSupported,
            usageAccessSupported = caps.usageAccessSupported,
            accessibilitySupported = caps.accessibilitySupported,
            systemCleanerPackage = caps.systemCleanerPackage,
            customRomAppActivity = caps.customRomAppActivity
        )
    }

    @Suppress("DEPRECATION")
    fun externalCacheDirsFor(packageName: String): List<File> {
        val extRoot = Environment.getExternalStorageDirectory()
        val base = File(extRoot, "Android/data/$packageName")
        return listOf(
            File(base, "cache"),
            File(base, "files/cache")
        )
    }

    fun loadInstalledApps(context: Context): List<AppCacheItem> {
        val pm = context.packageManager
        val usageGranted = hasUsageStatsPermission(context)
        val statsManager = if (usageGranted) {
            context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
        } else {
            null
        }
        val userHandle = Process.myUserHandle()
        val selfPkg = context.packageName

        val installed = try {
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
        } catch (_: Exception) {
            emptyList()
        }

        @Suppress("DEPRECATION")
        val extRoot = Environment.getExternalStorageDirectory()

        val results = ArrayList<AppCacheItem>(installed.size)
        for (info in installed) {
            val pkg = info.packageName ?: continue
            if (pkg == selfPkg) continue

            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

            val label = try {
                pm.getApplicationLabel(info)?.toString()?.trim().orEmpty().ifEmpty { pkg }
            } catch (_: Exception) {
                pkg
            }

            var versionName = ""
            var firstInstallTime = 0L
            try {
                val pi = pm.getPackageInfo(pkg, 0)
                versionName = pi.versionName.orEmpty()
                firstInstallTime = pi.firstInstallTime
            } catch (_: Exception) {
            }

            val apkSize = try {
                val src = info.publicSourceDir
                if (!src.isNullOrBlank()) File(src).length().coerceAtLeast(0L) else 0L
            } catch (_: Exception) {
                0L
            }

            val canLaunch = try {
                pm.getLeanbackLaunchIntentForPackage(pkg) != null || pm.getLaunchIntentForPackage(pkg) != null
            } catch (_: Exception) {
                false
            }

            val icon = try {
                pm.getApplicationIcon(info)
            } catch (_: Exception) {
                null
            }

            val baseDataDir = File(extRoot, "Android/data/$pkg")
            val extCacheDir = File(baseDataDir, "cache")
            val extFilesDir = File(baseDataDir, "files")
            val extFilesCacheDir = File(extFilesDir, "cache")

            val extCacheSize = AccessibilityTextMatcher.computeDirectorySize(extCacheDir)
            val extFilesCacheSize = AccessibilityTextMatcher.computeDirectorySize(extFilesCacheDir)
            val externalCache = extCacheSize + extFilesCacheSize
            val externalFilesTotal = AccessibilityTextMatcher.computeDirectorySize(extFilesDir)
            val externalFilesOnly = (externalFilesTotal - extFilesCacheSize).coerceAtLeast(0L)

            var internalCache = -1L
            var dataBytes = -1L
            var appBytes = -1L
            if (statsManager != null) {
                try {
                    val stats = statsManager.queryStatsForPackage(
                        StorageManager.UUID_DEFAULT,
                        pkg,
                        userHandle
                    )
                    internalCache = stats.cacheBytes.coerceAtLeast(0L)
                    dataBytes = stats.dataBytes.coerceAtLeast(0L)
                    appBytes = stats.appBytes.coerceAtLeast(0L)
                } catch (_: Exception) {
                    internalCache = -1L
                }
            }

            results.add(
                AppCacheItem(
                    packageName = pkg,
                    appName = label,
                    isSystemApp = isSystem,
                    internalCacheBytes = internalCache,
                    externalCacheBytes = externalCache,
                    externalFilesBytes = externalFilesOnly,
                    dataBytes = dataBytes,
                    appBytes = appBytes,
                    apkSizeBytes = apkSize,
                    versionName = versionName,
                    firstInstallTime = firstInstallTime,
                    canLaunch = canLaunch,
                    icon = icon
                )
            )
        }

        return results.sortedWith(
            compareByDescending<AppCacheItem> { it.totalCacheBytes }
                .thenBy { it.appName.lowercase() }
        )
    }

    fun clearExternalCacheForPackage(packageName: String): Pair<Int, Long> {
        var totalFiles = 0
        var totalBytes = 0L
        for (dir in externalCacheDirsFor(packageName)) {
            val (files, bytes) = AccessibilityTextMatcher.deleteDirectoryContents(dir)
            totalFiles += files
            totalBytes += bytes
        }
        return totalFiles to totalBytes
    }

    fun clearAllExternalCaches(packages: List<String>): Pair<Int, Long> {
        var totalFiles = 0
        var totalBytes = 0L
        for (pkg in packages) {
            val (files, bytes) = clearExternalCacheForPackage(pkg)
            totalFiles += files
            totalBytes += bytes
        }
        return totalFiles to totalBytes
    }

    @Suppress("DEPRECATION")
    fun scanJunkAndApks(): List<JunkFileItem> {
        val extRoot = Environment.getExternalStorageDirectory()
        val scanRoots = listOf(
            File(extRoot, "Download"),
            File(extRoot, "FileTransfer"),
            File(extRoot, "Documents"),
            File(extRoot, "Movies")
        )
        val items = mutableListOf<JunkFileItem>()

        fun walk(dir: File, depth: Int) {
            if (depth > 2 || !dir.exists() || !dir.isDirectory) return
            if (dir.name == BACKUP_FOLDER_NAME) return
            val children = dir.listFiles() ?: return
            for (child in children) {
                if (child.isDirectory && child.name == BACKUP_FOLDER_NAME) continue
                if (child.isDirectory) {
                    val sub = child.listFiles()
                    val isEmpty = sub != null && sub.isEmpty()
                    val cat = AccessibilityTextMatcher.classifyJunkFile(child.name, 0L, true, isEmpty)
                    if (cat != null) {
                        items.add(
                            JunkFileItem(
                                name = child.name,
                                path = child.absolutePath,
                                sizeBytes = 0L,
                                category = cat,
                                lastModified = child.lastModified()
                            )
                        )
                    } else {
                        walk(child, depth + 1)
                    }
                } else if (child.isFile) {
                    val len = child.length().coerceAtLeast(0L)
                    val cat = AccessibilityTextMatcher.classifyJunkFile(child.name, len, false, false)
                    if (cat != null) {
                        items.add(
                            JunkFileItem(
                                name = child.name,
                                path = child.absolutePath,
                                sizeBytes = len,
                                category = cat,
                                lastModified = child.lastModified()
                            )
                        )
                    }
                }
            }
        }

        for (root in scanRoots) {
            walk(root, 0)
        }

        return items.sortedWith(
            compareBy<JunkFileItem> {
                when (it.category) {
                    JunkCategory.APK -> 0
                    JunkCategory.TEMP_LOG -> 1
                    JunkCategory.EMPTY_DIR -> 2
                    JunkCategory.LARGE_FILE -> 3
                }
            }.thenByDescending { it.sizeBytes }
        )
    }

    fun deleteJunkItem(item: JunkFileItem): Boolean {
        return try {
            val f = File(item.path)
            if (!f.exists()) return false
            if (f.isDirectory) f.delete() else f.delete()
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Safely removes APK, TEMP_LOG, and EMPTY_DIR items. Never auto-deletes LARGE_FILE items!
     */
    fun cleanSafeJunk(items: List<JunkFileItem>): Pair<Int, Long> {
        var count = 0
        var freed = 0L
        for (item in items) {
            if (item.category == JunkCategory.LARGE_FILE) continue
            if (deleteJunkItem(item)) {
                count++
                freed += item.sizeBytes
            }
        }
        return count to freed
    }

    @Suppress("DEPRECATION")
    fun backupAppApk(context: Context, app: AppCacheItem): Pair<Boolean, String> {
        return try {
            val ai = context.packageManager.getApplicationInfo(app.packageName, 0)
            val srcPath = ai.publicSourceDir ?: return false to "APK path unavailable"
            val src = File(srcPath)
            if (!src.exists() || !src.isFile) return false to "Source APK not found"

            val fileName = AccessibilityTextMatcher.sanitizeBackupFilename(app.appName, app.versionName)
            val publicDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), BACKUP_FOLDER_NAME)
            val targetDir = try {
                if (publicDir.exists() || publicDir.mkdirs()) publicDir
                else File(context.getExternalFilesDir("Backups"), "").apply { mkdirs() }
            } catch (_: Exception) {
                File(context.getExternalFilesDir("Backups"), "").apply { mkdirs() }
            }

            val dest = File(targetDir, fileName)
            src.inputStream().use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            true to dest.absolutePath
        } catch (e: Exception) {
            false to (e.message ?: "Backup failed")
        }
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        val pm = context.packageManager
        val intent = try {
            pm.getLeanbackLaunchIntentForPackage(packageName)
                ?: pm.getLaunchIntentForPackage(packageName)
        } catch (_: Exception) {
            null
        } ?: return false
        return tryStartExplicit(context, intent)
    }

    fun uninstallApp(context: Context, packageName: String, isSystemApp: Boolean): Boolean {
        if (isSystemApp) return false
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return tryStartExplicit(context, intent)
    }

    private fun tryStartResolved(context: Context, intent: Intent): Boolean {
        return try {
            if (intent.resolveActivity(context.packageManager) == null) return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun tryStartExplicit(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openAppInfoSettings(
        context: Context,
        packageName: String,
        customRomAppActivity: String? = null
    ): SettingsLaunchResult {
        val detailsIntent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
        if (tryStartResolved(context, detailsIntent)) return SettingsLaunchResult.APP_DETAILS

        if (!customRomAppActivity.isNullOrBlank() && customRomAppActivity.contains("/")) {
            val (pkg, cls) = customRomAppActivity.split("/", limit = 2)
            val customIntent = Intent().apply {
                setClassName(pkg, cls)
                data = Uri.fromParts("package", packageName, null)
                putExtra("packageName", packageName)
                putExtra("package", packageName)
                putExtra("pkg", packageName)
            }
            if (tryStartExplicit(context, customIntent)) return SettingsLaunchResult.CUSTOM_ROM_APP_ACTIVITY
        }

        if (tryStartResolved(context, Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS))) {
            return SettingsLaunchResult.MANAGE_APPS
        }
        if (tryStartResolved(context, Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS))) {
            return SettingsLaunchResult.MANAGE_APPS
        }

        return SettingsLaunchResult.UNSUPPORTED_ON_ROM
    }

    fun openAllFilesAccessSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val specific = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.fromParts("package", context.packageName, null)
            )
            if (tryStartResolved(context, specific)) return true
            return tryStartResolved(context, Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
        return false
    }

    fun openUsageAccessSettings(context: Context): Boolean {
        return tryStartResolved(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    fun openAccessibilitySettings(context: Context): Boolean {
        return tryStartResolved(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun openSystemCleaner(context: Context, packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        val pm = context.packageManager
        val launch = try {
            pm.getLeanbackLaunchIntentForPackage(packageName)
                ?: pm.getLaunchIntentForPackage(packageName)
        } catch (_: Exception) {
            null
        }
        if (launch != null && tryStartExplicit(context, launch)) return true

        val exported = getExportedActivities(pm, packageName)
        for (act in exported) {
            val intent = Intent().setClassName(packageName, act)
            if (tryStartExplicit(context, intent)) return true
        }
        return false
    }

    fun openTvMainSettings(context: Context): Boolean {
        if (tryStartResolved(context, Intent(Settings.ACTION_SETTINGS))) return true
        for (pkg in knownCustomSettingsPackages) {
            val launch = try {
                context.packageManager.getLaunchIntentForPackage(pkg)
            } catch (_: Exception) {
                null
            }
            if (launch != null && tryStartExplicit(context, launch)) return true
        }
        return false
    }
}
