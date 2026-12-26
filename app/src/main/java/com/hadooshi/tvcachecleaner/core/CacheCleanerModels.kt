package com.hadooshi.tvcachecleaner.core

import android.graphics.drawable.Drawable
import java.util.Locale

data class AppCacheItem(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val internalCacheBytes: Long, // -1L when UsageStats permission is not granted / unavailable
    val externalCacheBytes: Long,
    val externalFilesBytes: Long = 0L,
    val dataBytes: Long = -1L,    // -1L when unavailable
    val appBytes: Long = -1L,     // -1L when unavailable
    val apkSizeBytes: Long = 0L,
    val versionName: String = "",
    val firstInstallTime: Long = 0L,
    val canLaunch: Boolean = false,
    val icon: Drawable? = null
) {
    val totalCacheBytes: Long
        get() = internalCacheBytes.coerceAtLeast(0L) + externalCacheBytes.coerceAtLeast(0L)

    val effectiveSizeBytes: Long
        get() {
            val statsTotal = appBytes.coerceAtLeast(0L) + dataBytes.coerceAtLeast(0L)
            return if (statsTotal > 0L) statsTotal else apkSizeBytes + externalCacheBytes + externalFilesBytes
        }
}

enum class JunkCategory {
    APK,
    TEMP_LOG,
    EMPTY_DIR,
    LARGE_FILE
}

data class JunkFileItem(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val category: JunkCategory,
    val lastModified: Long
)

data class DeviceHardwareInfo(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val abis: String,
    val screenResolution: String,
    val densityDpi: Int,
    val ramUsedBytes: Long,
    val ramTotalBytes: Long,
    val storageFreeBytes: Long,
    val storageTotalBytes: Long,
    val localIpAddress: String
)

data class StorageSummary(
    val freeBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val ramUsedBytes: Long = 0L,
    val ramTotalBytes: Long = 0L,
    val totalInternalCacheBytes: Long = 0L,
    val totalExternalCacheBytes: Long = 0L,
    val usageStatsGranted: Boolean = false,
    val storagePermissionGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val appDetailsSupported: Boolean = false,
    val manageAppsSupported: Boolean = false,
    val usageAccessSupported: Boolean = false,
    val accessibilitySupported: Boolean = false,
    val systemCleanerPackage: String? = null,
    val customRomAppActivity: String? = null
) {
    val totalCacheBytes: Long
        get() = totalInternalCacheBytes.coerceAtLeast(0L) + totalExternalCacheBytes.coerceAtLeast(0L)
}

enum class AppFilter {
    USER_APPS,
    ALL_APPS,
    JUNK_AND_APKS,
    DEVICE_INFO
}

enum class AppSortMode {
    CACHE_DESC,
    SIZE_DESC,
    NAME_ASC,
    NEWEST_FIRST
}

enum class AccentTheme(val colorHex: Long, val label: String) {
    CYAN(0xFF00E5FF, "Cyan"),
    EMERALD(0xFF00E676, "Emerald"),
    VIOLET(0xFFA855F7, "Violet"),
    AMBER(0xFFFFB300, "Amber")
}

enum class AppLanguage(val code: String, val nativeName: String, val isRtl: Boolean) {
    EN("en", "English", false),
    FA("fa", "فارسی", true),
    AR("ar", "العربية", true),
    TR("tr", "Türkçe", false),
    AZ("az", "Azərbaycanca", false),
    ES("es", "Español", false);

    companion object {
        fun fromCode(code: String?): AppLanguage {
            if (code.isNullOrBlank()) return EN
            val clean = code.trim().lowercase(Locale.ROOT)
            return entries.firstOrNull { it.code == clean || clean.startsWith("${it.code}-") || clean.startsWith("${it.code}_") }
                ?: EN
        }
    }
}

enum class SettingsLaunchResult {
    APP_DETAILS,
    CUSTOM_ROM_APP_ACTIVITY,
    MANAGE_APPS,
    UNSUPPORTED_ON_ROM,
    FAILED
}

object ByteFormatter {
    fun format(bytes: Long): String {
        if (bytes < 0L) return "—"
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }
}
