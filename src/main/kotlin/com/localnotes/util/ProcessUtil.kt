package com.localnotes.util

import java.io.File
import java.nio.file.Path

/**
 * 进程管理工具：PID 文件、优雅关闭
 */
object ProcessUtil {

    private val pidDir: Path = Path.of(System.getProperty("user.home"), ".local-notes")
    private val pidFile: File = pidDir.resolve("local-notes.pid").toFile()

    fun writePid() {
        pidDir.toFile().mkdirs()
        val pid = ProcessHandle.current().pid()
        pidFile.writeText(pid.toString())
    }

    fun readPid(): Long? {
        return if (pidFile.exists()) {
            try {
                pidFile.readText().trim().toLongOrNull()
            } catch (e: Exception) {
                null
            }
        } else null
    }

    fun deletePid() {
        pidFile.delete()
    }

    fun isServiceRunning(pid: Long): Boolean {
        return try {
            ProcessHandle.of(pid).map { it.isAlive }.orElse(false)
        } catch (e: Exception) {
            false
        }
    }

    fun shutdownExisting() {
        val pid = readPid() ?: return
        if (isServiceRunning(pid)) {
            println("Stopping existing service (PID: $pid)...")
            try {
                ProcessHandle.of(pid).ifPresent { handle ->
                    handle.destroy()
                    // Wait up to 5 seconds for graceful shutdown
                    val terminated = handle.onExit().toCompletableFuture().get().let { true }
                    if (!terminated) {
                        handle.destroyForcibly()
                    }
                }
            } catch (e: Exception) {
                println("Warning: failed to stop existing service: ${e.message}")
            }
        }
        deletePid()
    }
}
