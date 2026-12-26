package com.hadooshi.tvcachecleaner.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hadooshi.tvcachecleaner.core.AccentTheme
import com.hadooshi.tvcachecleaner.core.AccessibilityTextMatcher
import com.hadooshi.tvcachecleaner.core.AppCacheItem
import com.hadooshi.tvcachecleaner.core.AppFilter
import com.hadooshi.tvcachecleaner.core.AppLanguage
import com.hadooshi.tvcachecleaner.core.AppSortMode
import com.hadooshi.tvcachecleaner.core.ByteFormatter
import com.hadooshi.tvcachecleaner.core.DeviceHardwareInfo
import com.hadooshi.tvcachecleaner.core.JunkCategory
import com.hadooshi.tvcachecleaner.core.JunkFileItem
import com.hadooshi.tvcachecleaner.core.StorageSummary
import com.hadooshi.tvcachecleaner.service.BatchMode

private val BgDark = Color(0xFF070B14)
private val SurfaceCard = Color(0xFF10182B)
private val SurfaceElevated = Color(0xFF152039)
private val SurfaceFocused = Color(0xFF182C4E)
private val BorderSubtle = Color(0xFF1F3052)
private val NeonEmerald = Color(0xFF00E676)
private val NeonAmber = Color(0xFFFFB300)
private val NeonRose = Color(0xFFFF4081)
private val TextPrimary = Color(0xFFF1F5F9)
private val TextSecondary = Color(0xFF94A3B8)

@Composable
fun TvCacheCleanerScreen(
    language: AppLanguage,
    accentTheme: AccentTheme,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectAccent: (AccentTheme) -> Unit,
    summary: StorageSummary,
    deviceInfo: DeviceHardwareInfo?,
    apps: List<AppCacheItem>,
    junkItems: List<JunkFileItem>,
    isLoading: Boolean,
    activeFilter: AppFilter,
    onFilterChange: (AppFilter) -> Unit,
    sortMode: AppSortMode,
    onCycleSort: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedPackage: String?,
    onSelectPackage: (String) -> Unit,
    selectedJunkPath: String?,
    onSelectJunkPath: (String) -> Unit,
    batchSelectMode: Boolean,
    selectedForUninstall: Set<String>,
    onToggleBatchSelectMode: () -> Unit,
    onToggleUninstallSelection: (String) -> Unit,
    onStartBatchUninstall: () -> Unit,
    statusMessage: String?,
    batchMode: BatchMode,
    batchCompleted: Int,
    batchTotal: Int,
    onRefresh: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenSystemCleaner: () -> Unit,
    onOpenTvSettings: () -> Unit,
    onClearAllExternal: () -> Unit,
    onStartAutoClearAll: () -> Unit,
    onCancelBatch: () -> Unit,
    onClearExternalOnly: (AppCacheItem) -> Unit,
    onClearInternal: (AppCacheItem) -> Unit,
    onLaunchApp: (AppCacheItem) -> Unit,
    onBackupApk: (AppCacheItem) -> Unit,
    onUninstallApp: (AppCacheItem) -> Unit,
    onDeleteJunk: (JunkFileItem) -> Unit,
    onCleanSafeJunk: () -> Unit
) {
    val s = AppStrings.forLanguage(language)
    val accent = Color(accentTheme.colorHex)
    val layoutDir = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val inspectorPrimaryFocus = remember { FocusRequester() }

    var showSettingsDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }

    val filteredApps = remember(apps, activeFilter, sortMode, searchQuery) {
        AccessibilityTextMatcher.filterAndSortApps(apps, activeFilter, sortMode, searchQuery)
    }

    val selectedApp = remember(filteredApps, selectedPackage) {
        filteredApps.firstOrNull { it.packageName == selectedPackage } ?: filteredApps.firstOrNull()
    }

    val selectedJunk = remember(junkItems, selectedJunkPath) {
        junkItems.firstOrNull { it.path == selectedJunkPath } ?: junkItems.firstOrNull()
    }

    val directAppInfoAvailable = summary.appDetailsSupported ||
        summary.customRomAppActivity != null ||
        summary.manageAppsSupported

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BgDark)
                .padding(horizontal = 22.dp, vertical = 12.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.5.dp, accent, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = s.appTitle,
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.appSubtitle,
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (summary.ramTotalBytes > 0L) {
                        InfoPill(
                            label = s.ramLabel,
                            value = "${ByteFormatter.format(summary.ramUsedBytes)} / ${ByteFormatter.format(summary.ramTotalBytes)}",
                            accent = NeonAmber
                        )
                    }
                    InfoPill(
                        label = s.storageFree,
                        value = if (summary.totalBytes > 0L) ByteFormatter.format(summary.freeBytes) else "—",
                        accent = NeonEmerald
                    )
                    InfoPill(
                        label = s.totalCache,
                        value = ByteFormatter.format(summary.totalCacheBytes),
                        accent = accent
                    )
                    TvFocusChip(
                        text = s.settings,
                        icon = Icons.Default.Palette,
                        accent = accent,
                        focusBorder = accent,
                        onClick = { showSettingsDialog = true }
                    )
                    TvFocusChip(
                        text = s.refresh,
                        icon = Icons.Default.Refresh,
                        accent = accent,
                        focusBorder = accent,
                        onClick = onRefresh
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Permissions & Quick Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                TvFocusChip(
                    text = if (summary.storagePermissionGranted) s.permStorageOk else s.permStorage,
                    icon = if (summary.storagePermissionGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                    accent = if (summary.storagePermissionGranted) NeonEmerald else NeonAmber,
                    focusBorder = accent,
                    onClick = onRequestStoragePermission
                )
                TvFocusChip(
                    text = when {
                        summary.usageStatsGranted -> s.permUsageOk
                        summary.usageAccessSupported -> s.permUsage
                        else -> s.permUsageUnsupported
                    },
                    icon = if (summary.usageStatsGranted) Icons.Default.CheckCircle else Icons.Default.Storage,
                    accent = when {
                        summary.usageStatsGranted -> NeonEmerald
                        summary.usageAccessSupported -> NeonAmber
                        else -> TextSecondary
                    },
                    focusBorder = accent,
                    onClick = onOpenUsageAccess
                )
                if (summary.accessibilitySupported || summary.accessibilityEnabled) {
                    TvFocusChip(
                        text = if (summary.accessibilityEnabled) s.permAutoClearOk else s.permAutoClear,
                        icon = if (summary.accessibilityEnabled) Icons.Default.CheckCircle else Icons.Default.AutoAwesome,
                        accent = if (summary.accessibilityEnabled) NeonEmerald else accent,
                        focusBorder = accent,
                        onClick = onOpenAccessibility
                    )
                }
                if (!summary.systemCleanerPackage.isNullOrBlank()) {
                    TvFocusChip(
                        text = s.systemCleaner,
                        icon = Icons.Default.RocketLaunch,
                        accent = accent,
                        focusBorder = accent,
                        onClick = onOpenSystemCleaner
                    )
                }

                Spacer(Modifier.weight(1f))

                when {
                    batchMode != BatchMode.NONE -> {
                        TvFocusChip(
                            text = "${s.cancelBatch} (${s.batchProgressMsg(batchCompleted, batchTotal)})",
                            icon = Icons.Default.Warning,
                            accent = NeonRose,
                            focusBorder = accent,
                            filled = true,
                            onClick = onCancelBatch
                        )
                    }
                    batchSelectMode -> {
                        TvFocusChip(
                            text = s.batchUninstallStart(selectedForUninstall.size),
                            icon = Icons.Default.DeleteSweep,
                            accent = NeonRose,
                            focusBorder = accent,
                            filled = true,
                            onClick = onStartBatchUninstall
                        )
                        TvFocusChip(
                            text = s.cancel,
                            icon = null,
                            accent = TextSecondary,
                            focusBorder = accent,
                            onClick = onToggleBatchSelectMode
                        )
                    }
                    else -> {
                        TvFocusChip(
                            text = s.clearAllExternal,
                            icon = Icons.Default.CleaningServices,
                            accent = NeonEmerald,
                            focusBorder = accent,
                            filled = true,
                            onClick = onClearAllExternal
                        )
                        if (summary.accessibilitySupported && directAppInfoAvailable) {
                            TvFocusChip(
                                text = s.autoClearAll,
                                icon = Icons.Default.AutoAwesome,
                                accent = accent,
                                focusBorder = accent,
                                onClick = onStartAutoClearAll
                            )
                        }
                        TvFocusChip(
                            text = s.batchUninstall,
                            icon = Icons.Default.DeleteSweep,
                            accent = NeonRose,
                            focusBorder = accent,
                            onClick = onToggleBatchSelectMode
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Filter Tabs + Sort + Search Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val userCount = apps.count { !it.isSystemApp }
                FilterTabChip(
                    text = "${s.tabUserApps} ($userCount)",
                    selected = activeFilter == AppFilter.USER_APPS,
                    accent = accent,
                    onClick = { onFilterChange(AppFilter.USER_APPS) }
                )
                FilterTabChip(
                    text = "${s.tabAllApps} (${apps.size})",
                    selected = activeFilter == AppFilter.ALL_APPS,
                    accent = accent,
                    onClick = { onFilterChange(AppFilter.ALL_APPS) }
                )
                FilterTabChip(
                    text = "${s.tabJunk} (${junkItems.size})",
                    selected = activeFilter == AppFilter.JUNK_AND_APKS,
                    accent = accent,
                    onClick = { onFilterChange(AppFilter.JUNK_AND_APKS) }
                )
                FilterTabChip(
                    text = s.tabDeviceInfo,
                    selected = activeFilter == AppFilter.DEVICE_INFO,
                    accent = accent,
                    onClick = { onFilterChange(AppFilter.DEVICE_INFO) }
                )

                Spacer(Modifier.weight(1f))

                if (activeFilter == AppFilter.USER_APPS || activeFilter == AppFilter.ALL_APPS) {
                    TvFocusChip(
                        text = s.sortLabel(sortMode),
                        icon = Icons.AutoMirrored.Filled.Sort,
                        accent = accent,
                        focusBorder = accent,
                        onClick = onCycleSort
                    )
                    TvFocusChip(
                        text = if (searchQuery.isBlank()) s.search else "${s.search}: $searchQuery",
                        icon = Icons.Default.Search,
                        accent = if (searchQuery.isBlank()) TextSecondary else accent,
                        focusBorder = accent,
                        onClick = { showSearchDialog = true }
                    )
                    if (searchQuery.isNotBlank()) {
                        TvFocusChip(
                            text = s.clearSearch,
                            icon = null,
                            accent = NeonRose,
                            focusBorder = accent,
                            onClick = { onSearchQueryChange("") }
                        )
                    }
                } else if (activeFilter == AppFilter.JUNK_AND_APKS && junkItems.any { it.category != JunkCategory.LARGE_FILE }) {
                    TvFocusChip(
                        text = s.cleanSafeJunk,
                        icon = Icons.Default.DeleteSweep,
                        accent = NeonAmber,
                        focusBorder = accent,
                        filled = true,
                        onClick = onCleanSafeJunk
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Main Content
            when {
                isLoading -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        color = SurfaceCard,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = accent)
                                Spacer(Modifier.height(12.dp))
                                Text(s.scanning, color = TextSecondary, fontSize = 14.sp)
                            }
                        }
                    }
                }

                activeFilter == AppFilter.DEVICE_INFO -> {
                    DeviceInfoDashboard(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        info = deviceInfo,
                        summary = summary,
                        s = s,
                        accent = accent,
                        onOpenTvSettings = onOpenTvSettings
                    )
                }

                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Left Pane (60%)
                        Surface(
                            modifier = Modifier.weight(0.60f).fillMaxHeight(),
                            color = SurfaceCard,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            if (activeFilter == AppFilter.JUNK_AND_APKS) {
                                if (junkItems.isEmpty()) {
                                    EmptyState(s.noJunkFound)
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        items(junkItems, key = { it.path }) { item ->
                                            JunkListRow(
                                                item = item,
                                                s = s,
                                                accent = accent,
                                                isSelected = selectedJunk?.path == item.path,
                                                onFocused = { onSelectJunkPath(item.path) },
                                                onClick = {
                                                    onSelectJunkPath(item.path)
                                                    try { inspectorPrimaryFocus.requestFocus() } catch (_: Exception) {}
                                                }
                                            )
                                        }
                                    }
                                }
                            } else {
                                if (filteredApps.isEmpty()) {
                                    EmptyState(s.noAppsFound)
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        items(filteredApps, key = { it.packageName }) { app ->
                                            AppCacheRow(
                                                app = app,
                                                s = s,
                                                accent = accent,
                                                isSelected = selectedApp?.packageName == app.packageName,
                                                batchSelectMode = batchSelectMode,
                                                isCheckedForUninstall = selectedForUninstall.contains(app.packageName),
                                                onFocused = { onSelectPackage(app.packageName) },
                                                onClick = {
                                                    onSelectPackage(app.packageName)
                                                    if (batchSelectMode && !app.isSystemApp) {
                                                        onToggleUninstallSelection(app.packageName)
                                                    } else {
                                                        try { inspectorPrimaryFocus.requestFocus() } catch (_: Exception) {}
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Right Inspector (40%)
                        Surface(
                            modifier = Modifier.weight(0.40f).fillMaxHeight(),
                            color = SurfaceCard,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            if (activeFilter == AppFilter.JUNK_AND_APKS) {
                                JunkInspectorPane(
                                    item = selectedJunk,
                                    s = s,
                                    accent = accent,
                                    primaryFocusRequester = inspectorPrimaryFocus,
                                    onDelete = onDeleteJunk
                                )
                            } else {
                                AppInspectorPane(
                                    app = selectedApp,
                                    s = s,
                                    accent = accent,
                                    summary = summary,
                                    directAppInfoAvailable = directAppInfoAvailable,
                                    primaryFocusRequester = inspectorPrimaryFocus,
                                    onClearExternalOnly = onClearExternalOnly,
                                    onClearInternal = onClearInternal,
                                    onLaunchApp = onLaunchApp,
                                    onBackupApk = onBackupApk,
                                    onUninstallApp = onUninstallApp
                                )
                            }
                        }
                    }
                }
            }

            // Status Banner
            if (!statusMessage.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.12f))
                        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = NeonEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = statusMessage,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Settings Dialog (6 languages + 4 accent themes)
        if (showSettingsDialog) {
            SettingsModal(
                s = s,
                currentLanguage = language,
                currentAccent = accentTheme,
                accentColor = accent,
                onSelectLanguage = onSelectLanguage,
                onSelectAccent = onSelectAccent,
                onDismiss = { showSettingsDialog = false }
            )
        }

        // Search Dialog
        if (showSearchDialog) {
            SearchModal(
                s = s,
                initialQuery = searchQuery,
                accentColor = accent,
                onApply = {
                    onSearchQueryChange(it)
                    showSearchDialog = false
                },
                onDismiss = { showSearchDialog = false }
            )
        }
    }
}

@Composable
private fun EmptyState(text: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text = text, color = TextSecondary, fontSize = 14.sp)
    }
}

@Composable
private fun InfoPill(label: String, value: String, accent: Color) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceCard)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = TextSecondary, fontSize = 9.sp)
        Text(value, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TvFocusChip(
    text: String,
    icon: ImageVector?,
    accent: Color,
    focusBorder: Color,
    filled: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val bg = when {
        focused -> SurfaceFocused
        filled -> accent.copy(alpha = 0.18f)
        else -> SurfaceCard
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(if (focused) 2.dp else 1.dp, if (focused) focusBorder else accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (focused) focusBorder else accent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            color = if (focused) Color.White else TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun FilterTabChip(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val bg = when {
        focused -> SurfaceFocused
        selected -> accent.copy(alpha = 0.2f)
        else -> SurfaceCard
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(if (focused) 2.dp else 1.dp, if (focused) accent else if (selected) accent.copy(alpha = 0.7f) else BorderSubtle, RoundedCornerShape(20.dp))
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = if (selected || focused) Color.White else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun AppCacheRow(
    app: AppCacheItem,
    s: UiStrings,
    accent: Color,
    isSelected: Boolean,
    batchSelectMode: Boolean,
    isCheckedForUninstall: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val iconBitmap = remember(app.packageName, app.icon) { drawableToBitmap(app.icon) }
    val bg = when {
        focused -> SurfaceFocused
        isSelected -> SurfaceElevated
        else -> Color(0xFF0C1424)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(if (focused) 2.dp else 1.dp, if (focused) accent else if (isSelected) accent.copy(alpha = 0.45f) else BorderSubtle.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (batchSelectMode && !app.isSystemApp) {
            Icon(
                imageVector = if (isCheckedForUninstall) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                contentDescription = null,
                tint = if (isCheckedForUninstall) NeonRose else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        AppIconBox(bitmap = iconBitmap, sizeDp = 38, accent = accent)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = app.appName,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (app.isSystemApp) NeonAmber.copy(alpha = 0.16f) else NeonEmerald.copy(alpha = 0.16f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = if (app.isSystemApp) s.systemBadge else s.userBadge,
                        color = if (app.isSystemApp) NeonAmber else NeonEmerald,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(
                text = app.packageName,
                color = TextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = ByteFormatter.format(app.totalCacheBytes),
                color = if (app.totalCacheBytes > 0L) accent else TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = ByteFormatter.format(app.effectiveSizeBytes),
                color = TextSecondary,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun JunkListRow(
    item: JunkFileItem,
    s: UiStrings,
    accent: Color,
    isSelected: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val (icon, badgeColor) = when (item.category) {
        JunkCategory.APK -> Icons.Default.Android to NeonEmerald
        JunkCategory.TEMP_LOG -> Icons.AutoMirrored.Filled.InsertDriveFile to NeonAmber
        JunkCategory.EMPTY_DIR -> Icons.Default.FolderOpen to accent
        JunkCategory.LARGE_FILE -> Icons.Default.Warning to NeonRose
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (focused) SurfaceFocused else if (isSelected) SurfaceElevated else Color(0xFF0C1424))
            .border(if (focused) 2.dp else 1.dp, if (focused) accent else if (isSelected) accent.copy(alpha = 0.45f) else BorderSubtle.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = badgeColor, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(s.junkCategoryLabel(item.category), color = badgeColor, fontSize = 10.sp)
        }
        Text(
            text = if (item.category == JunkCategory.EMPTY_DIR) "0 B" else ByteFormatter.format(item.sizeBytes),
            color = badgeColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AppInspectorPane(
    app: AppCacheItem?,
    s: UiStrings,
    accent: Color,
    summary: StorageSummary,
    directAppInfoAvailable: Boolean,
    primaryFocusRequester: FocusRequester,
    onClearExternalOnly: (AppCacheItem) -> Unit,
    onClearInternal: (AppCacheItem) -> Unit,
    onLaunchApp: (AppCacheItem) -> Unit,
    onBackupApk: (AppCacheItem) -> Unit,
    onUninstallApp: (AppCacheItem) -> Unit
) {
    if (app == null) {
        EmptyState(s.selectAppHint)
        return
    }
    val iconBitmap = remember(app.packageName, app.icon) { drawableToBitmap(app.icon) }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconBox(bitmap = iconBitmap, sizeDp = 42, accent = accent)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.appName, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(app.packageName, color = TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MiniStat(s.versionLabel, app.versionName.ifBlank { "—" }, TextPrimary)
                MiniStat(s.apkSizeLabel, if (app.apkSizeBytes > 0L) ByteFormatter.format(app.apkSizeBytes) else "—", TextPrimary)
            }
            Spacer(Modifier.height(4.dp))
            StatRow(s.externalCache, ByteFormatter.format(app.externalCacheBytes), NeonEmerald, true)
            StatRow(s.externalFiles, ByteFormatter.format(app.externalFilesBytes), TextSecondary)
            StatRow(
                s.internalCache,
                when {
                    app.internalCacheBytes >= 0L -> ByteFormatter.format(app.internalCacheBytes)
                    summary.usageAccessSupported -> "—"
                    else -> s.hiddenByRom
                },
                if (app.internalCacheBytes >= 0L) accent else NeonAmber
            )
            if (app.dataBytes >= 0L) {
                StatRow(s.appDataSize, ByteFormatter.format(app.dataBytes), TextSecondary)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TvActionButton(
                title = s.btnClearExternal,
                icon = Icons.Default.CleaningServices,
                accent = NeonEmerald,
                focusBorder = accent,
                primary = true,
                modifier = Modifier.focusRequester(primaryFocusRequester),
                onClick = { onClearExternalOnly(app) }
            )
            TvActionButton(
                title = s.btnClearInternal,
                icon = Icons.Default.Settings,
                accent = if (directAppInfoAvailable) accent else NeonAmber,
                focusBorder = accent,
                primary = false,
                onClick = { onClearInternal(app) }
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (app.canLaunch) {
                    TvActionButton(
                        title = s.btnLaunchApp,
                        icon = Icons.Default.PlayArrow,
                        accent = accent,
                        focusBorder = accent,
                        primary = false,
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchApp(app) }
                    )
                }
                TvActionButton(
                    title = s.btnBackupApk,
                    icon = Icons.Default.SaveAlt,
                    accent = NeonEmerald,
                    focusBorder = accent,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    onClick = { onBackupApk(app) }
                )
            }
            if (!app.isSystemApp) {
                TvActionButton(
                    title = s.btnUninstall,
                    icon = Icons.Default.Delete,
                    accent = NeonRose,
                    focusBorder = accent,
                    primary = false,
                    onClick = { onUninstallApp(app) }
                )
            }
        }
    }
}

@Composable
private fun JunkInspectorPane(
    item: JunkFileItem?,
    s: UiStrings,
    accent: Color,
    primaryFocusRequester: FocusRequester,
    onDelete: (JunkFileItem) -> Unit
) {
    if (item == null) {
        EmptyState(s.selectJunkHint)
        return
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(s.junkCategoryLabel(item.category), color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(item.name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(item.path, color = TextSecondary, fontSize = 11.sp)
            Spacer(Modifier.height(12.dp))
            StatRow(
                s.apkSizeLabel,
                if (item.category == JunkCategory.EMPTY_DIR) "0 B" else ByteFormatter.format(item.sizeBytes),
                NeonAmber,
                true
            )
        }
        TvActionButton(
            title = s.btnDeleteItem,
            icon = Icons.Default.Delete,
            accent = NeonRose,
            focusBorder = accent,
            primary = true,
            modifier = Modifier.focusRequester(primaryFocusRequester),
            onClick = { onDelete(item) }
        )
    }
}

@Composable
private fun DeviceInfoDashboard(
    modifier: Modifier,
    info: DeviceHardwareInfo?,
    summary: StorageSummary,
    s: UiStrings,
    accent: Color,
    onOpenTvSettings: () -> Unit
) {
    if (info == null) {
        EmptyState("—")
        return
    }
    val ramProgress = if (info.ramTotalBytes > 0L) (info.ramUsedBytes.toFloat() / info.ramTotalBytes).coerceIn(0f, 1f) else 0f
    val storageUsed = (info.storageTotalBytes - info.storageFreeBytes).coerceAtLeast(0L)
    val storageProgress = if (info.storageTotalBytes > 0L) (storageUsed.toFloat() / info.storageTotalBytes).coerceIn(0f, 1f) else 0f

    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            color = SurfaceCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.tabDeviceInfo, color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                StatRow(s.hwManufacturer, info.manufacturer, TextPrimary)
                StatRow(s.hwModel, info.model, TextPrimary)
                StatRow(s.hwAndroid, "Android ${info.androidVersion} (API ${info.sdkInt})", NeonEmerald)
                StatRow(s.hwAbis, info.abis, accent)
                StatRow(s.hwResolution, "${info.screenResolution} (${info.densityDpi} dpi)", TextPrimary)
                StatRow(s.hwLocalIp, info.localIpAddress, accent)
            }
        }
        Surface(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            color = SurfaceCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MeterCard(
                        icon = Icons.Default.Memory,
                        title = s.hwRamUsage,
                        value = "${ByteFormatter.format(info.ramUsedBytes)} / ${ByteFormatter.format(info.ramTotalBytes)}",
                        progress = ramProgress,
                        color = NeonAmber
                    )
                    MeterCard(
                        icon = Icons.Default.Storage,
                        title = s.hwStorageUsage,
                        value = "${ByteFormatter.format(storageUsed)} / ${ByteFormatter.format(info.storageTotalBytes)}",
                        progress = storageProgress,
                        color = accent
                    )
                    Text(s.hwCapabilities, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    StatRow("App Info Intent", if (summary.appDetailsSupported || summary.manageAppsSupported) s.supported else s.restricted, if (summary.appDetailsSupported || summary.manageAppsSupported) NeonEmerald else NeonAmber)
                    StatRow("Usage Access", if (summary.usageAccessSupported) s.supported else s.restricted, if (summary.usageAccessSupported) NeonEmerald else NeonAmber)
                    StatRow("Accessibility Auto-Clear", if (summary.accessibilitySupported) s.supported else s.restricted, if (summary.accessibilitySupported) NeonEmerald else NeonAmber)
                }
                TvActionButton(
                    title = s.tvSettings,
                    icon = Icons.Default.Settings,
                    accent = accent,
                    focusBorder = accent,
                    primary = false,
                    onClick = onOpenTvSettings
                )
            }
        }
    }
}

@Composable
private fun MeterCard(icon: ImageVector, title: String, value: String, progress: Float, color: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceElevated)
            .padding(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = Color(0xFF0A1224)
        )
    }
}

@Composable
private fun SettingsModal(
    s: UiStrings,
    currentLanguage: AppLanguage,
    currentAccent: AccentTheme,
    accentColor: Color,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectAccent: (AccentTheme) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SurfaceCard,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(20.dp).width(420.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(s.settingsDialogTitle, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(s.languageSection, color = TextSecondary, fontSize = 12.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.take(3).forEach { lang ->
                        FilterTabChip(
                            text = lang.nativeName,
                            selected = lang == currentLanguage,
                            accent = accentColor,
                            onClick = { onSelectLanguage(lang) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.drop(3).forEach { lang ->
                        FilterTabChip(
                            text = lang.nativeName,
                            selected = lang == currentLanguage,
                            accent = accentColor,
                            onClick = { onSelectLanguage(lang) }
                        )
                    }
                }

                Text(s.accentSection, color = TextSecondary, fontSize = 12.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccentTheme.entries.forEach { theme ->
                        var focused by remember { mutableStateOf(false) }
                        val c = Color(theme.colorHex)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (focused) SurfaceFocused else SurfaceElevated)
                                .border(if (focused || theme == currentAccent) 2.dp else 1.dp, if (focused || theme == currentAccent) c else BorderSubtle, RoundedCornerShape(12.dp))
                                .onFocusChanged { focused = it.isFocused }
                                .focusable()
                                .clickable { onSelectAccent(theme) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(c))
                            Spacer(Modifier.width(6.dp))
                            Text(theme.label, color = TextPrimary, fontSize = 11.sp)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TvFocusChip(
                        text = s.close,
                        icon = null,
                        accent = accentColor,
                        focusBorder = accentColor,
                        filled = true,
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchModal(
    s: UiStrings,
    initialQuery: String,
    accentColor: Color,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(initialQuery) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SurfaceCard,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(20.dp).width(380.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(s.search, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(s.searchPlaceholder, color = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TvFocusChip(s.clearSearch, null, NeonRose, accentColor, onClick = { onApply("") })
                    Spacer(Modifier.width(8.dp))
                    TvFocusChip(s.cancel, null, TextSecondary, accentColor, onClick = onDismiss)
                    Spacer(Modifier.width(8.dp))
                    TvFocusChip(s.apply, Icons.Default.Search, accentColor, accentColor, filled = true, onClick = { onApply(draft.trim()) })
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column {
        Text(label, color = TextSecondary, fontSize = 9.sp)
        Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StatRow(label: String, value: String, valueColor: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextSecondary, fontSize = 11.sp)
        Text(value, color = valueColor, fontSize = if (bold) 12.sp else 11.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TvActionButton(
    title: String,
    icon: ImageVector,
    accent: Color,
    focusBorder: Color,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (focused) SurfaceFocused else if (primary) accent.copy(alpha = 0.2f) else SurfaceElevated)
            .border(if (focused) 2.dp else 1.dp, if (focused) focusBorder else accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = if (focused) focusBorder else accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(title, color = if (focused) Color.White else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AppIconBox(bitmap: ImageBitmap?, sizeDp: Int, accent: Color) {
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(sizeDp.dp).clip(RoundedCornerShape(9.dp)))
    } else {
        Box(
            modifier = Modifier.size(sizeDp.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF152440)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Android, null, tint = accent, modifier = Modifier.size((sizeDp * 0.6f).dp))
        }
    }
}

private fun drawableToBitmap(drawable: Drawable?): ImageBitmap? {
    if (drawable == null) return null
    return try {
        val raw = if (drawable is BitmapDrawable && drawable.bitmap != null) {
            drawable.bitmap
        } else {
            val w = drawable.intrinsicWidth.coerceIn(1, 96)
            val h = drawable.intrinsicHeight.coerceIn(1, 96)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        }
        raw.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}
