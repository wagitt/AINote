package com.localnotes.service

import kotlinx.coroutines.*
import java.nio.file.*
import java.nio.file.StandardWatchEventKinds.*

/**
 * 文件系统监听器：监听 notes 目录的 .md 文件变化
 * 使用 JDK WatchService + Kotlin 协程
 */
class NoteWatcher(
    private val notesDir: Path,
    private val onChanged: () -> Unit
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var watcher: WatchService? = null
    private var running = false

    /**
     * 启动文件监听
     */
    fun start() {
        if (running) return
        running = true

        scope.launch {
            try {
                watcher = FileSystems.getDefault().newWatchService()
                notesDir.register(
                    watcher,
                    ENTRY_CREATE,
                    ENTRY_MODIFY,
                    ENTRY_DELETE
                )

                var lastEventTime = 0L
                var pendingRefresh = false

                while (running && isActive) {
                    val key = withTimeoutOrNull(500) {
                        watcher?.take()
                    }

                    if (key != null) {
                        var hasRelevantEvent = false
                        for (event in key.pollEvents()) {
                            val fileName = event.context() as? Path ?: continue
                            if (fileName.toString().endsWith(".md") ||
                                fileName.toString().endsWith(".MD")
                            ) {
                                hasRelevantEvent = true
                            }
                        }

                        if (hasRelevantEvent) {
                            lastEventTime = System.currentTimeMillis()
                            pendingRefresh = true
                        }

                        if (!key.reset()) {
                            println("Warning: watch key invalid, restarting watcher...")
                            key.cancel()
                            restartWatcher()
                        }
                    }

                    // Debounce: refresh 200ms after last event
                    if (pendingRefresh && System.currentTimeMillis() - lastEventTime > 200) {
                        pendingRefresh = false
                        onChanged()
                    }
                }
            } catch (e: CancellationException) {
                // Expected when stopping
            } catch (e: ClosedWatchServiceException) {
                // Watcher was closed
            } catch (e: Exception) {
                println("Error in file watcher: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    /**
     * 停止文件监听
     */
    fun stop() {
        running = false
        try {
            watcher?.close()
        } catch (e: Exception) {
            // Ignore
        }
        scope.cancel()
    }

    private suspend fun restartWatcher() {
        try {
            watcher?.close()
        } catch (e: Exception) { /* ignore */ }

        delay(500)
        watcher = FileSystems.getDefault().newWatchService()
        notesDir.register(watcher, ENTRY_CREATE, ENTRY_MODIFY, ENTRY_DELETE)
    }
}
