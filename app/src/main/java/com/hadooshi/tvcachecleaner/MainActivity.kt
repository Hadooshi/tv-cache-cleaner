package com.hadooshi.tvcachecleaner

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.hadooshi.tvcachecleaner.core.AccentTheme
import com.hadooshi.tvcachecleaner.core.AccessibilityTextMatcher
import com.hadooshi.tvcachecleaner.core.AppCacheItem
import com.hadooshi.tvcachecleaner.core.AppFilter
import com.hadooshi.tvcachecleaner.core.AppLanguage
import com.hadooshi.tvcachecleaner.core.AppPreferences
import com.hadooshi.tvcachecleaner.core.AppSortMode
import com.hadooshi.tvcachecleaner.core.ByteFormatter
import com.hadooshi.tvcachecleaner.core.DeviceHardwareInfo
import com.hadooshi.tvcachecleaner.core.JunkFileItem
import com.hadooshi.tvcachecleaner.core.SettingsLaunchResult
import com.hadooshi.tvcachecleaner.core.StorageAndCacheManager
import com.hadooshi.tvcachecleaner.core.StorageSummary
import com.hadooshi.tvcachecleaner.service.BatchMode
import com.hadooshi.tvcachecleaner.service.CacheCleanerAutomationBus
import com.hadooshi.tvcachecleaner.ui.AppStrings
import com.hadooshi.tvcachecleaner.ui.TvCacheCleanerScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var language by mutableStateOf(AppLanguage.EN)
    private var accentTheme by mutableStateOf(AccentTheme.CYAN)
    private var summary by mutableStateOf(StorageSummary())
    private var deviceInfo by mutableStateOf<DeviceHardwareInfo?>(null)
    private var apps by mutableStateOf<List<AppCacheItem>>(emptyList())
    private var junkItems by mutableStateOf<List<JunkFileItem>>(emptyList())
    private var isLoading by mutableStateOf(true)
    private var activeFilter by mutableStateOf(AppFilter.USER_APPS)
    private var sortMode by mutableStateOf(AppSortMode.CACHE_DESC)
    private var searchQuery by mutableStateOf("")
    private var selectedPackage by mutableStateOf<String?>(null)
    private var selectedJunkPath by mutableStateOf<String?>(null)
    private var batchSelectMode by mutableStateOf(false)
    private var selectedForUninstall by mutableStateOf<Set<String>>(emptySet())
    private var statusMessage by mutableStateOf<String?>(null)

    private val batchHandler = Handler(Looper.getMainLooper())

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        refreshAll()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        language = AppPreferences.loadLanguage(this)
        accentTheme = AppPreferences.loadAccentTheme(this)

        setContent {
            val batchMode by CacheCleanerAutomationBus.batchMode.collectAsState()
            TvCacheCleanerScreen(
                language = language,
                accentTheme = accentTheme,
                onSelectLanguage = {
                    language = it
                    AppPreferences.saveLanguage(this, it)
                },
                onSelectAccent = {
                    accentTheme = it
                    AppPreferences.saveAccentTheme(this, it)
                },
                summary = summary,
                deviceInfo = deviceInfo,
                apps = apps,
                junkItems = junkItems,
                isLoading = isLoading,
                activeFilter = activeFilter,
                onFilterChange = { activeFilter = it },
                sortMode = sortMode,
                onCycleSort = {
                    val values = AppSortMode.entries
                    sortMode = values[(sortMode.ordinal + 1) % values.size]
                },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                selectedPackage = selectedPackage,
                onSelectPackage = { selectedPackage = it },
                selectedJunkPath = selectedJunkPath,
                onSelectJunkPath = { selectedJunkPath = it },
                batchSelectMode = batchSelectMode,
                selectedForUninstall = selectedForUninstall,
                onToggleBatchSelectMode = {
                    batchSelectMode = !batchSelectMode
                    if (!batchSelectMode) selectedForUninstall = emptySet()
                },
                onToggleUninstallSelection = { pkg ->
                    selectedForUninstall = if (selectedForUninstall.contains(pkg)) {
                        selectedForUninstall - pkg
                    } else {
                        selectedForUninstall + pkg
                    }
                },
                onStartBatchUninstall = { startBatchUninstall() },
                statusMessage = statusMessage,
                batchMode = batchMode,
                batchCompleted = CacheCleanerAutomationBus.completedInBatch,
                batchTotal = CacheCleanerAutomationBus.totalInBatch,
                onRefresh = { refreshAll() },
                onRequestStoragePermission = { requestStoragePermissions() },
                onOpenUsageAccess = {
                    if (!StorageAndCacheManager.openUsageAccessSettings(this)) {
                        statusMessage = currentStrings().romUsageUnsupportedMsg
                    }
                },
                onOpenAccessibility = {
                    if (!StorageAndCacheManager.openAccessibilitySettings(this)) {
                        statusMessage = currentStrings().romAccessibilityUnsupportedMsg
                    }
                },
                onOpenSystemCleaner = {
                    if (!StorageAndCacheManager.openSystemCleaner(this, summary.systemCleanerPackage)) {
                        statusMessage = currentStrings().settingsLaunchFail
                    }
                },
                onOpenTvSettings = {
                    if (!StorageAndCacheManager.openTvMainSettings(this)) {
                        statusMessage = currentStrings().settingsLaunchFail
                    }
                },
                onClearAllExternal = { clearAllExternalCaches() },
                onStartAutoClearAll = { startBatchAutoClear() },
                onCancelBatch = {
                    batchHandler.removeCallbacksAndMessages(null)
                    CacheCleanerAutomationBus.cancelAll()
                    refreshAll()
                },
                onClearExternalOnly = { clearSingleExternal(it) },
                onClearInternal = { openInternalCacheCleanup(it) },
                onLaunchApp = { app ->
                    if (!StorageAndCacheManager.launchApp(this, app.packageName)) {
                        statusMessage = currentStrings().launchFailMsg(app.appName)
                    }
                },
                onBackupApk = { app -> backupApk(app) },
                onUninstallApp = { app ->
                    if (StorageAndCacheManager.uninstallApp(this, app.packageName, app.isSystemApp)) {
                        statusMessage = currentStrings().uninstallStartedMsg(app.appName)
                    }
                },
                onDeleteJunk = { deleteJunk(it) },
                onCleanSafeJunk = { cleanSafeJunk() }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        val pending = CacheCleanerAutomationBus.consumeStatusMessage()
        if (!pending.isNullOrBlank()) {
            statusMessage = pending
        }
        refreshAll()
        maybeContinueBatchQueue()
    }

    override fun onDestroy() {
        batchHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun currentStrings() = AppStrings.forLanguage(language)

    private fun requestStoragePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!StorageAndCacheManager.openAllFilesAccessSettings(this)) {
                statusMessage = currentStrings().settingsLaunchFail
            }
        } else {
            storagePermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }

    private fun refreshAll() {
        lifecycleScope.launch {
            isLoading = apps.isEmpty()
            val result = withContext(Dispatchers.IO) {
                val installed = StorageAndCacheManager.loadInstalledApps(this@MainActivity)
                val junk = StorageAndCacheManager.scanJunkAndApks()
                val caps = StorageAndCacheManager.inspectTvCapabilities(this@MainActivity)
                val overview = StorageAndCacheManager.loadStorageOverview(this@MainActivity, installed, caps)
                val hw = StorageAndCacheManager.loadDeviceHardwareInfo(this@MainActivity)
                Quadruple(installed, junk, overview, hw)
            }
            apps = result.first
            junkItems = result.second
            summary = result.third
            deviceInfo = result.fourth
            isLoading = false

            if (selectedPackage == null && apps.isNotEmpty()) {
                selectedPackage = apps.firstOrNull { !it.isSystemApp }?.packageName ?: apps.first().packageName
            }
            if (selectedJunkPath == null && junkItems.isNotEmpty()) {
                selectedJunkPath = junkItems.first().path
            }
        }
    }

    private fun clearSingleExternal(app: AppCacheItem) {
        lifecycleScope.launch {
            val (_, freed) = withContext(Dispatchers.IO) {
                StorageAndCacheManager.clearExternalCacheForPackage(app.packageName)
            }
            statusMessage = currentStrings().clearedExternalMsg(app.appName, ByteFormatter.format(freed))
            refreshAll()
        }
    }

    private fun openInternalCacheCleanup(app: AppCacheItem) {
        val accessOn = StorageAndCacheManager.isAccessibilityServiceEnabled(this)
        if (accessOn) {
            CacheCleanerAutomationBus.armSingle(app.packageName)
        }
        val result = StorageAndCacheManager.openAppInfoSettings(
            context = this,
            packageName = app.packageName,
            customRomAppActivity = summary.customRomAppActivity
        )
        statusMessage = when (result) {
            SettingsLaunchResult.APP_DETAILS -> if (accessOn) {
                currentStrings().openedAppInfoAutoMsg(app.appName)
            } else {
                currentStrings().openedAppInfoMsg(app.appName)
            }
            SettingsLaunchResult.CUSTOM_ROM_APP_ACTIVITY,
            SettingsLaunchResult.MANAGE_APPS -> currentStrings().openedAppInfoMsg(app.appName)
            SettingsLaunchResult.UNSUPPORTED_ON_ROM -> {
                CacheCleanerAutomationBus.cancelAll()
                currentStrings().romAppInfoUnsupportedMsg
            }
            SettingsLaunchResult.FAILED -> {
                CacheCleanerAutomationBus.cancelAll()
                currentStrings().settingsLaunchFail
            }
        }
    }

    private fun clearAllExternalCaches() {
        lifecycleScope.launch {
            val targets = AccessibilityTextMatcher.filterAndSortApps(apps, activeFilter, sortMode, searchQuery)
                .ifEmpty { apps }
                .map { it.packageName }
            val (_, freed) = withContext(Dispatchers.IO) {
                StorageAndCacheManager.clearAllExternalCaches(targets)
            }
            statusMessage = currentStrings().clearedAllExternalMsg(targets.size, ByteFormatter.format(freed))
            refreshAll()
        }
    }

    private fun startBatchAutoClear() {
        if (!StorageAndCacheManager.isAccessibilityServiceEnabled(this)) {
            statusMessage = currentStrings().romAutoClearNeedService
            if (!StorageAndCacheManager.openAccessibilitySettings(this)) {
                statusMessage = currentStrings().romAccessibilityUnsupportedMsg
            }
            return
        }
        val targets = AccessibilityTextMatcher.filterAndSortApps(apps, AppFilter.USER_APPS)
            .filter { !summary.usageStatsGranted || it.totalCacheBytes > 0L }
            .map { it.packageName }
        if (targets.isEmpty()) {
            statusMessage = currentStrings().noAppsFound
            return
        }
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                StorageAndCacheManager.clearAllExternalCaches(targets)
            }
            CacheCleanerAutomationBus.armBatchClear(targets)
            maybeContinueBatchQueue()
        }
    }

    private fun startBatchUninstall() {
        val targets = selectedForUninstall.toList()
        if (targets.isEmpty()) {
            batchSelectMode = false
            return
        }
        batchSelectMode = false
        selectedForUninstall = emptySet()
        CacheCleanerAutomationBus.armBatchUninstall(targets)
        maybeContinueBatchQueue()
    }

    private fun maybeContinueBatchQueue() {
        val mode = CacheCleanerAutomationBus.batchMode.value
        if (mode == BatchMode.NONE) return
        if (mode == BatchMode.AUTO_CLEAR_CACHE && !StorageAndCacheManager.isAccessibilityServiceEnabled(this)) {
            CacheCleanerAutomationBus.cancelAll()
            return
        }
        batchHandler.removeCallbacksAndMessages(null)
        batchHandler.postDelayed({
            val nextPkg = CacheCleanerAutomationBus.pollNextBatchPackage()
            if (nextPkg == null) {
                statusMessage = currentStrings().batchDoneMsg
                refreshAll()
                return@postDelayed
            }
            when (mode) {
                BatchMode.AUTO_CLEAR_CACHE -> {
                    val result = StorageAndCacheManager.openAppInfoSettings(
                        context = this,
                        packageName = nextPkg,
                        customRomAppActivity = summary.customRomAppActivity
                    )
                    if (result == SettingsLaunchResult.UNSUPPORTED_ON_ROM || result == SettingsLaunchResult.FAILED) {
                        CacheCleanerAutomationBus.cancelAll()
                        statusMessage = currentStrings().romAppInfoUnsupportedMsg
                    }
                }
                BatchMode.UNINSTALL -> {
                    StorageAndCacheManager.uninstallApp(this, nextPkg, isSystemApp = false)
                }
                BatchMode.NONE -> Unit
            }
        }, 420L)
    }

    private fun backupApk(app: AppCacheItem) {
        lifecycleScope.launch {
            val (ok, detail) = withContext(Dispatchers.IO) {
                StorageAndCacheManager.backupAppApk(this@MainActivity, app)
            }
            statusMessage = if (ok) currentStrings().backupOkMsg(detail) else currentStrings().backupFailMsg(detail)
        }
    }

    private fun deleteJunk(item: JunkFileItem) {
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                StorageAndCacheManager.deleteJunkItem(item)
            }
            statusMessage = if (ok) currentStrings().junkDeletedMsg(item.name) else currentStrings().junkDeleteFailMsg(item.name)
            refreshAll()
        }
    }

    private fun cleanSafeJunk() {
        lifecycleScope.launch {
            val (count, freed) = withContext(Dispatchers.IO) {
                StorageAndCacheManager.cleanSafeJunk(junkItems)
            }
            statusMessage = currentStrings().safeJunkCleanedMsg(count, ByteFormatter.format(freed))
            refreshAll()
        }
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
