package com.hadooshi.tvcachecleaner.service

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.hadooshi.tvcachecleaner.core.AccessibilityTextMatcher

class CacheCleanerAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastActionTimeMs = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!CacheCleanerAutomationBus.isArmed()) return
        if (CacheCleanerAutomationBus.clickedClearCache) return

        val now = System.currentTimeMillis()
        if (now - lastActionTimeMs < 280L) return

        val root = rootInActiveWindow ?: return
        val pkgName = root.packageName?.toString().orEmpty()
        if (pkgName == packageName) return

        val clearCacheNode = findMatchingNode(root) { text ->
            AccessibilityTextMatcher.isClearCacheLabel(text)
        }

        if (clearCacheNode != null) {
            val targetPkg = CacheCleanerAutomationBus.currentTarget ?: pkgName
            val needDoubleBack = CacheCleanerAutomationBus.enteredStorageSubpage
            val clickableNode = findClickableTarget(clearCacheNode)

            val wasEnabled = (clickableNode?.isEnabled == true) || clearCacheNode.isEnabled
            if (wasEnabled && clickableNode != null) {
                lastActionTimeMs = now
                clickableNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                CacheCleanerAutomationBus.markClearCacheHandled("Cleared cache: $targetPkg")
                scheduleReturnBack(delayMs = 520L, doubleBack = needDoubleBack)
            } else {
                lastActionTimeMs = now
                CacheCleanerAutomationBus.markClearCacheHandled("Already empty: $targetPkg")
                scheduleReturnBack(delayMs = 240L, doubleBack = needDoubleBack)
            }
            return
        }

        if (!CacheCleanerAutomationBus.enteredStorageSubpage) {
            val storageNode = findMatchingNode(root) { text ->
                AccessibilityTextMatcher.isStorageMenuLabel(text)
            }
            if (storageNode != null) {
                val clickableStorage = findClickableTarget(storageNode)
                if (clickableStorage != null && clickableStorage.isEnabled) {
                    lastActionTimeMs = now
                    CacheCleanerAutomationBus.markEnteredStorageSubpage()
                    clickableStorage.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
            }
        }
    }

    private fun scheduleReturnBack(delayMs: Long, doubleBack: Boolean) {
        mainHandler.postDelayed({
            performGlobalAction(GLOBAL_ACTION_BACK)
            if (doubleBack) {
                mainHandler.postDelayed({
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }, 360L)
            }
        }, delayMs)
    }

    private fun findMatchingNode(
        root: AccessibilityNodeInfo,
        predicate: (String) -> Boolean
    ): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 220) {
            val node = queue.removeFirst()
            visited++

            val text = node.text?.toString().orEmpty()
            val desc = node.contentDescription?.toString().orEmpty()
            if ((text.isNotBlank() && predicate(text)) || (desc.isNotBlank() && predicate(desc))) {
                return node
            }

            val count = node.childCount
            for (i in 0 until count) {
                val child = node.getChild(i) ?: continue
                queue.add(child)
            }
        }
        return null
    }

    private fun findClickableTarget(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var cur: AccessibilityNodeInfo? = node
        var depth = 0
        while (cur != null && depth < 5) {
            if (cur.isClickable) return cur
            cur = cur.parent
            depth++
        }
        return node
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
