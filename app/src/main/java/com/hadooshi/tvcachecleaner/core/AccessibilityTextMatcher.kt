package com.hadooshi.tvcachecleaner.core

import java.io.File
import java.util.Locale

object AccessibilityTextMatcher {

    const val LARGE_FILE_THRESHOLD_BYTES = 50L * 1024L * 1024L

    private val destructiveKeywords = listOf(
        // English
        "clear data", "clear storage", "delete data", "erase data", "manage space",
        "uninstall", "force stop", "disable",
        // Persian
        "پاک کردن داده‌ها", "پاک کردن داده ها", "پاک کردن داده", "حذف داده‌ها", "حذف داده",
        "پاک کردن اطلاعات", "حذف اطلاعات", "توقف اجباری", "حذف نصب", "لغو نصب", "غیرفعال",
        // Arabic
        "مسح البيانات", "محو البيانات", "مسح مساحة التخزين", "إدارة المساحة",
        "إلغاء التثبيت", "فرض الإيقاف", "إيقاف إجباري", "تعطيل",
        // Turkish
        "verileri temizle", "verileri sil", "depolamayı temizle", "kaldır", "durmaya zorla", "devre dışı",
        // Azerbaijani
        "məlumatları sil", "məlumatları təmizlə", "yaddaşı təmizlə", "sil", "məcburi dayandır",
        // Spanish
        "borrar datos", "eliminar datos", "borrar almacenamiento", "liberar espacio",
        "desinstalar", "forzar detención", "inhabilitar"
    )

    private val clearCacheKeywords = listOf(
        // English
        "clear cache",
        // Persian
        "پاک کردن حافظه پنهان", "پاک کردن حافظه‌پنهان", "پاک‌کردن حافظه پنهان",
        "پاک کردن کش", "پاک‌کردن کش", "حذف حافظه پنهان", "حذف حافظه‌پنهان",
        "پاکسازی حافظه پنهان", "پاک‌سازی حافظه پنهان", "حذف کش", "پاکسازی کش", "پاک‌سازی کش",
        // Arabic
        "مسح ذاكرة التخزين المؤقت", "محو ذاكرة التخزين المؤقت", "مسح الذاكرة المؤقتة",
        "حذف ذاكرة التخزين المؤقت", "مسح الكاش", "تنظيف الكاش",
        // Turkish
        "önbelleği temizle", "ön belleği temizle", "önbelleği sil",
        // Azerbaijani
        "keşi təmizlə", "keşi sil", "müvəqqəti yaddaşı təmizlə",
        // Spanish
        "borrar caché", "eliminar caché", "limpiar caché", "borrar memoria caché", "borrar cache"
    )

    private val storageMenuKeywords = listOf(
        // English
        "storage & cache", "storage and cache", "storage",
        // Persian
        "فضای ذخیره‌سازی", "فضای ذخیره سازی", "محل ذخیره", "حافظه",
        // Arabic
        "التخزين وذاكرة التخزين المؤقت", "مساحة التخزين", "التخزين",
        // Turkish
        "depolama ve önbellek", "depolama",
        // Azerbaijani
        "yaddaş və keş", "yaddaş",
        // Spanish
        "almacenamiento y caché", "almacenamiento"
    )

    private val clearActionTokens = listOf(
        "clear", "erase", "delete", "پاک", "حذف", "مسح", "محو", "temizle", "təmizlə", "borrar", "eliminar", "limpiar"
    )

    private val cacheTokens = listOf(
        "cache", "caché", "پنهان", "کش", "المؤقت", "كاش", "önbellek", "önbelleği", "keş"
    )

    private fun normalize(raw: String): String {
        return raw
            .lowercase(Locale.ROOT)
            .replace('\u200c', ' ')
            .replace('\u064a', '\u06cc') // Arabic yeh -> Persian yeh
            .replace('\u0643', '\u06a9') // Arabic kaf -> Persian kaf
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private val normalizedDestructive = destructiveKeywords.map(::normalize)
    private val normalizedClearCache = clearCacheKeywords.map(::normalize)
    private val normalizedStorageMenu = storageMenuKeywords.map(::normalize)
    private val normalizedClearTokens = clearActionTokens.map(::normalize)
    private val normalizedCacheTokens = cacheTokens.map(::normalize)

    fun isClearCacheLabel(text: String): Boolean {
        val norm = normalize(text)
        if (norm.isEmpty()) return false
        if (normalizedDestructive.any { norm.contains(it) }) return false
        return normalizedClearCache.any { norm.contains(it) }
    }

    fun isStorageMenuLabel(text: String): Boolean {
        val norm = normalize(text)
        if (norm.isEmpty()) return false
        if (normalizedDestructive.any { norm.contains(it) }) return false
        if (normalizedClearTokens.any { norm.contains(it) }) return false
        // Avoid matching pure "Cache" button rows; allow combined "Storage & cache" menu rows
        if (normalizedCacheTokens.any { norm.contains(it) }) {
            return norm.contains("storage & cache") ||
                norm.contains("storage and cache") ||
                norm.contains("depolama ve") ||
                norm.contains("almacenamiento y") ||
                norm.contains("yaddaş və") ||
                norm.contains("التخزين و")
        }
        return normalizedStorageMenu.any { norm == it || norm.startsWith("$it ") || norm.contains(" $it") }
    }

    fun findBestCustomRomAppActivity(exportedActivities: List<String>): String? {
        val tier1 = listOf("appdetail", "appinfo", "applicationinfo", "app_detail", "app_info")
        val tier2 = listOf("appmanage", "manageapp", "applist", "applications", "apps")
        val tier3 = listOf("storage", "cache", "memory", "clean")

        val ranked = exportedActivities.mapNotNull { name ->
            val low = name.lowercase(Locale.ROOT)
            val score = when {
                tier1.any { low.contains(it) } -> 1
                tier2.any { low.contains(it) } -> 2
                tier3.any { low.contains(it) } -> 3
                else -> null
            }
            score?.let { it to name }
        }

        return ranked.minByOrNull { it.first }?.second
    }

    fun filterAndSortApps(
        items: List<AppCacheItem>,
        filter: AppFilter,
        sortMode: AppSortMode = AppSortMode.CACHE_DESC,
        query: String = ""
    ): List<AppCacheItem> {
        val q = query.trim().lowercase(Locale.ROOT)
        val filtered = items
            .asSequence()
            .filter { item ->
                when (filter) {
                    AppFilter.USER_APPS -> !item.isSystemApp
                    AppFilter.ALL_APPS -> true
                    else -> false
                }
            }
            .filter { item ->
                if (q.isEmpty()) true
                else item.appName.lowercase(Locale.ROOT).contains(q) ||
                    item.packageName.lowercase(Locale.ROOT).contains(q)
            }

        val comparator = when (sortMode) {
            AppSortMode.CACHE_DESC -> compareByDescending<AppCacheItem> { it.totalCacheBytes }
                .thenByDescending { it.effectiveSizeBytes }
                .thenBy { it.appName.lowercase(Locale.ROOT) }
            AppSortMode.SIZE_DESC -> compareByDescending<AppCacheItem> { it.effectiveSizeBytes }
                .thenBy { it.appName.lowercase(Locale.ROOT) }
            AppSortMode.NAME_ASC -> compareBy<AppCacheItem> { it.appName.lowercase(Locale.ROOT) }
            AppSortMode.NEWEST_FIRST -> compareByDescending<AppCacheItem> { it.firstInstallTime }
                .thenBy { it.appName.lowercase(Locale.ROOT) }
        }

        return filtered.sortedWith(comparator).toList()
    }

    fun classifyJunkFile(
        name: String,
        sizeBytes: Long,
        isDirectory: Boolean,
        isEmptyDir: Boolean
    ): JunkCategory? {
        if (isDirectory) {
            return if (isEmptyDir) JunkCategory.EMPTY_DIR else null
        }
        val low = name.lowercase(Locale.ROOT)
        return when {
            low.endsWith(".apk") || low.endsWith(".apkm") || low.endsWith(".xapk") -> JunkCategory.APK
            low.endsWith(".tmp") || low.endsWith(".temp") || low.endsWith(".log") || low.endsWith(".bak") -> JunkCategory.TEMP_LOG
            sizeBytes >= LARGE_FILE_THRESHOLD_BYTES -> JunkCategory.LARGE_FILE
            else -> null
        }
    }

    fun sanitizeBackupFilename(appName: String, versionName: String): String {
        val cleanName = appName
            .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
            .trim('_')
            .ifEmpty { "app" }
            .take(40)
        val cleanVer = versionName
            .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
            .trim('_')
            .ifEmpty { "1" }
            .take(20)
        return "${cleanName}_v${cleanVer}.apk"
    }

    fun computeDirectorySize(dir: File): Long {
        if (!dir.exists() || !dir.isDirectory) return 0L
        var total = 0L
        val children = dir.listFiles() ?: return 0L
        for (child in children) {
            total += if (child.isDirectory) computeDirectorySize(child) else child.length().coerceAtLeast(0L)
        }
        return total
    }

    fun deleteDirectoryContents(dir: File): Pair<Int, Long> {
        if (!dir.exists() || !dir.isDirectory) return 0 to 0L
        var deletedCount = 0
        var freedBytes = 0L
        val children = dir.listFiles() ?: return 0 to 0L
        for (child in children) {
            if (child.isDirectory) {
                val (subCount, subBytes) = deleteDirectoryContents(child)
                deletedCount += subCount
                freedBytes += subBytes
                child.delete()
            } else {
                val len = child.length().coerceAtLeast(0L)
                if (child.delete()) {
                    deletedCount++
                    freedBytes += len
                }
            }
        }
        return deletedCount to freedBytes
    }
}
