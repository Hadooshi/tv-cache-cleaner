package com.hadooshi.tvcachecleaner

import com.hadooshi.tvcachecleaner.core.AccessibilityTextMatcher
import com.hadooshi.tvcachecleaner.core.AppCacheItem
import com.hadooshi.tvcachecleaner.core.AppFilter
import com.hadooshi.tvcachecleaner.core.AppLanguage
import com.hadooshi.tvcachecleaner.core.AppSortMode
import com.hadooshi.tvcachecleaner.core.ByteFormatter
import com.hadooshi.tvcachecleaner.core.JunkCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class CacheCleanerLogicTest {

    @Test
    fun byteFormatter_formatsAllUnitsCorrectly() {
        assertEquals("—", ByteFormatter.format(-1L))
        assertEquals("0 B", ByteFormatter.format(0L))
        assertEquals("512 B", ByteFormatter.format(512L))
        assertEquals("1.0 KB", ByteFormatter.format(1024L))
        assertEquals("12.5 MB", ByteFormatter.format((12.5 * 1024 * 1024).toLong()))
        assertEquals("2.00 GB", ByteFormatter.format(2L * 1024L * 1024L * 1024L))
    }

    @Test
    fun appLanguage_resolvesAllSixLanguagesWithProperRtlFlags() {
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("en-US"))
        assertEquals(AppLanguage.FA, AppLanguage.fromCode("fa_IR"))
        assertEquals(AppLanguage.AR, AppLanguage.fromCode("ar"))
        assertEquals(AppLanguage.TR, AppLanguage.fromCode("tr-TR"))
        assertEquals(AppLanguage.AZ, AppLanguage.fromCode("az"))
        assertEquals(AppLanguage.ES, AppLanguage.fromCode("es-MX"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("zz"))

        assertTrue(AppLanguage.FA.isRtl && AppLanguage.AR.isRtl)
        assertFalse(AppLanguage.EN.isRtl || AppLanguage.TR.isRtl || AppLanguage.AZ.isRtl || AppLanguage.ES.isRtl)
    }

    @Test
    fun isClearCacheLabel_matchesAllSixLanguagesAndRejectsDestructiveActions() {
        assertTrue(AccessibilityTextMatcher.isClearCacheLabel("Clear cache"))
        assertTrue(AccessibilityTextMatcher.isClearCacheLabel("پاک کردن حافظه پنهان"))
        assertTrue(AccessibilityTextMatcher.isClearCacheLabel("پاک\u200cکردن کش"))
        assertTrue(AccessibilityTextMatcher.isClearCacheLabel("مسح ذاكرة التخزين المؤقت"))
        assertTrue(AccessibilityTextMatcher.isClearCacheLabel("Önbelleği temizle"))
        assertTrue(AccessibilityTextMatcher.isClearCacheLabel("Keşi təmizlə"))
        assertTrue(AccessibilityTextMatcher.isClearCacheLabel("Borrar caché"))

        assertFalse(AccessibilityTextMatcher.isClearCacheLabel("Clear data"))
        assertFalse(AccessibilityTextMatcher.isClearCacheLabel("Clear storage"))
        assertFalse(AccessibilityTextMatcher.isClearCacheLabel("Uninstall"))
        assertFalse(AccessibilityTextMatcher.isClearCacheLabel("Force stop"))
        assertFalse(AccessibilityTextMatcher.isClearCacheLabel("پاک کردن داده‌ها"))
        assertFalse(AccessibilityTextMatcher.isClearCacheLabel("مسح البيانات"))
        assertFalse(AccessibilityTextMatcher.isClearCacheLabel("Verileri temizle"))
        assertFalse(AccessibilityTextMatcher.isClearCacheLabel("Məlumatları sil"))
        assertFalse(AccessibilityTextMatcher.isClearCacheLabel("Borrar datos"))
    }

    @Test
    fun isStorageMenuLabel_matchesAllSixLanguagesAndRejectsClearButtons() {
        assertTrue(AccessibilityTextMatcher.isStorageMenuLabel("Storage"))
        assertTrue(AccessibilityTextMatcher.isStorageMenuLabel("Storage & cache"))
        assertTrue(AccessibilityTextMatcher.isStorageMenuLabel("فضای ذخیره‌سازی"))
        assertTrue(AccessibilityTextMatcher.isStorageMenuLabel("التخزين"))
        assertTrue(AccessibilityTextMatcher.isStorageMenuLabel("Depolama ve önbellek"))
        assertTrue(AccessibilityTextMatcher.isStorageMenuLabel("Yaddaş"))
        assertTrue(AccessibilityTextMatcher.isStorageMenuLabel("Almacenamiento"))

        assertFalse(AccessibilityTextMatcher.isStorageMenuLabel("Clear storage"))
        assertFalse(AccessibilityTextMatcher.isStorageMenuLabel("Clear cache"))
        assertFalse(AccessibilityTextMatcher.isStorageMenuLabel("پاک کردن حافظه پنهان"))
        assertFalse(AccessibilityTextMatcher.isStorageMenuLabel("مسح البيانات"))
        assertFalse(AccessibilityTextMatcher.isStorageMenuLabel("Verileri temizle"))
        assertFalse(AccessibilityTextMatcher.isStorageMenuLabel("Borrar datos"))
    }

    @Test
    fun filterAndSortApps_supportsAllFourSortModesAndSearch() {
        val sample = listOf(
            AppCacheItem("sys.a", "System A", true, 5000L, 1000L, apkSizeBytes = 100L, firstInstallTime = 10L),
            AppCacheItem("usr.alpha", "Alpha", false, 100L, 50L, apkSizeBytes = 9000L, firstInstallTime = 30L),
            AppCacheItem("usr.zeta", "Zeta", false, 1000L, 2000L, apkSizeBytes = 500L, firstInstallTime = 20L),
            AppCacheItem("usr.beta", "Beta", false, -1L, 150L, apkSizeBytes = 1500L, firstInstallTime = 40L)
        )

        assertEquals(
            listOf("usr.zeta", "usr.alpha", "usr.beta"),
            AccessibilityTextMatcher.filterAndSortApps(sample, AppFilter.USER_APPS, AppSortMode.CACHE_DESC).map { it.packageName }
        )
        assertEquals(
            listOf("usr.alpha", "usr.zeta", "usr.beta"),
            AccessibilityTextMatcher.filterAndSortApps(sample, AppFilter.USER_APPS, AppSortMode.SIZE_DESC).map { it.packageName }
        )
        assertEquals(
            listOf("usr.alpha", "usr.beta", "usr.zeta"),
            AccessibilityTextMatcher.filterAndSortApps(sample, AppFilter.USER_APPS, AppSortMode.NAME_ASC).map { it.packageName }
        )
        assertEquals(
            listOf("usr.beta", "usr.alpha", "usr.zeta"),
            AccessibilityTextMatcher.filterAndSortApps(sample, AppFilter.USER_APPS, AppSortMode.NEWEST_FIRST).map { it.packageName }
        )
        assertEquals(
            listOf("usr.zeta"),
            AccessibilityTextMatcher.filterAndSortApps(sample, AppFilter.ALL_APPS, AppSortMode.CACHE_DESC, "zeta").map { it.packageName }
        )
    }

    @Test
    fun classifyJunkFile_and_sanitizeBackupFilename() {
        assertEquals(JunkCategory.APK, AccessibilityTextMatcher.classifyJunkFile("app.apk", 100L, false, false))
        assertEquals(JunkCategory.TEMP_LOG, AccessibilityTextMatcher.classifyJunkFile("crash.log", 10L, false, false))
        assertEquals(JunkCategory.EMPTY_DIR, AccessibilityTextMatcher.classifyJunkFile("empty", 0L, true, true))
        assertNull(AccessibilityTextMatcher.classifyJunkFile("nonempty", 0L, true, false))
        assertEquals(JunkCategory.LARGE_FILE, AccessibilityTextMatcher.classifyJunkFile("movie.mp4", 60L * 1024L * 1024L, false, false))
        assertNull(AccessibilityTextMatcher.classifyJunkFile("photo.jpg", 200_000L, false, false))

        assertEquals("My_App_v1.2.3.apk", AccessibilityTextMatcher.sanitizeBackupFilename("My App!", "1.2.3"))
        assertEquals("app_v1.apk", AccessibilityTextMatcher.sanitizeBackupFilename("!!!", ""))
    }

    @Test
    fun findBestCustomRomAppActivity_prefersAppDetailsAndRejectsGenericMainActivity() {
        assertNull(AccessibilityTextMatcher.findBestCustomRomAppActivity(listOf("pkg.MainActivity", "pkg.SettingActivity")))
        assertEquals(
            "pkg.AppDetailActivity",
            AccessibilityTextMatcher.findBestCustomRomAppActivity(listOf("pkg.MainActivity", "pkg.StorageActivity", "pkg.AppDetailActivity"))
        )
    }

    @Test
    fun deleteDirectoryContents_deletesNestedFilesAndPreservesRootDirectory() {
        val root: File = Files.createTempDirectory("tv_cache_test").toFile()
        try {
            File(root, "thumb.bin").writeBytes(ByteArray(120))
            val sub = File(root, "nested").apply { mkdirs() }
            File(sub, "chunk.tmp").writeBytes(ByteArray(380))
            val (deletedCount, freedBytes) = AccessibilityTextMatcher.deleteDirectoryContents(root)
            assertEquals(2, deletedCount)
            assertEquals(500L, freedBytes)
            assertTrue(root.exists() && root.isDirectory)
            assertEquals(0, root.listFiles()?.size ?: -1)
        } finally {
            root.deleteRecursively()
        }
    }
}
