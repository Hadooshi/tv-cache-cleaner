package com.hadooshi.tvcachecleaner.service

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BatchMode {
    NONE,
    AUTO_CLEAR_CACHE,
    UNINSTALL
}

object CacheCleanerAutomationBus {

    private const val ARM_TIMEOUT_MS = 15_000L

    private val pendingQueue = ArrayDeque<String>()

    @Volatile
    var currentTarget: String? = null
        private set

    @Volatile
    private var armedUntilElapsedMs: Long = 0L

    @Volatile
    var enteredStorageSubpage: Boolean = false
        private set

    @Volatile
    var clickedClearCache: Boolean = false
        private set

    @Volatile
    var totalInBatch: Int = 0
        private set

    @Volatile
    var completedInBatch: Int = 0
        private set

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _batchMode = MutableStateFlow(BatchMode.NONE)
    val batchMode: StateFlow<BatchMode> = _batchMode.asStateFlow()

    @Synchronized
    fun armSingle(packageName: String) {
        pendingQueue.clear()
        currentTarget = packageName
        enteredStorageSubpage = false
        clickedClearCache = false
        totalInBatch = 1
        completedInBatch = 0
        armedUntilElapsedMs = SystemClock.elapsedRealtime() + ARM_TIMEOUT_MS
        _batchMode.value = BatchMode.NONE
    }

    @Synchronized
    fun armBatchClear(packages: List<String>) {
        pendingQueue.clear()
        pendingQueue.addAll(packages)
        totalInBatch = packages.size
        completedInBatch = 0
        currentTarget = null
        enteredStorageSubpage = false
        clickedClearCache = false
        _batchMode.value = if (pendingQueue.isNotEmpty()) BatchMode.AUTO_CLEAR_CACHE else BatchMode.NONE
    }

    @Synchronized
    fun armBatchUninstall(packages: List<String>) {
        pendingQueue.clear()
        pendingQueue.addAll(packages)
        totalInBatch = packages.size
        completedInBatch = 0
        currentTarget = null
        enteredStorageSubpage = false
        clickedClearCache = false
        _batchMode.value = if (pendingQueue.isNotEmpty()) BatchMode.UNINSTALL else BatchMode.NONE
    }

    @Synchronized
    fun pollNextBatchPackage(): String? {
        if (_batchMode.value == BatchMode.NONE) return null
        val next = pendingQueue.removeFirstOrNull()
        if (next == null) {
            _batchMode.value = BatchMode.NONE
            currentTarget = null
            armedUntilElapsedMs = 0L
            return null
        }
        currentTarget = next
        enteredStorageSubpage = false
        clickedClearCache = false
        if (_batchMode.value == BatchMode.AUTO_CLEAR_CACHE) {
            armedUntilElapsedMs = SystemClock.elapsedRealtime() + ARM_TIMEOUT_MS
        } else {
            completedInBatch++
            armedUntilElapsedMs = 0L
        }
        return next
    }

    @Synchronized
    fun isArmed(): Boolean {
        val target = currentTarget ?: return false
        if (target.isEmpty()) return false
        val active = SystemClock.elapsedRealtime() <= armedUntilElapsedMs
        if (!active) {
            currentTarget = null
            enteredStorageSubpage = false
            clickedClearCache = false
        }
        return active
    }

    @Synchronized
    fun markEnteredStorageSubpage() {
        enteredStorageSubpage = true
        armedUntilElapsedMs = SystemClock.elapsedRealtime() + ARM_TIMEOUT_MS
    }

    @Synchronized
    fun markClearCacheHandled(message: String? = null) {
        clickedClearCache = true
        completedInBatch++
        armedUntilElapsedMs = 0L
        currentTarget = null
        if (!message.isNullOrBlank()) {
            _statusMessage.value = message
        }
    }

    @Synchronized
    fun cancelAll() {
        pendingQueue.clear()
        currentTarget = null
        enteredStorageSubpage = false
        clickedClearCache = false
        armedUntilElapsedMs = 0L
        totalInBatch = 0
        completedInBatch = 0
        _batchMode.value = BatchMode.NONE
    }

    fun consumeStatusMessage(): String? {
        val msg = _statusMessage.value
        _statusMessage.value = null
        return msg
    }
}
