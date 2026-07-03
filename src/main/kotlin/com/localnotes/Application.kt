package com.localnotes

import com.localnotes.config.ConfigLoader
import com.localnotes.server.httpServer
import com.localnotes.service.NoteService
import com.localnotes.service.NoteWatcher
import com.localnotes.util.ProcessUtil
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import java.nio.file.Paths

fun main() {
    println("╔══════════════════════════════════════╗")
    println("║       Local Notes Service           ║")
    println("╚══════════════════════════════════════╝")

    // 检查并停止已有实例
    ProcessUtil.shutdownExisting()

    // 加载配置
    val config = ConfigLoader.load()
    println("→ Notes directory: ${config.notesDir}")
    println("→ Port: ${config.port}")

    // 初始化服务
    val notesDir = Paths.get(config.notesDir)
    val noteService = NoteService(notesDir)
    val noteWatcher = NoteWatcher(notesDir) {
        noteService.refreshCache()
    }

    // 启动文件监听
    noteWatcher.start()
    println("→ File watcher started")

    // 写入 PID
    ProcessUtil.writePid()

    // 注册关闭钩子
    Runtime.getRuntime().addShutdownHook(Thread {
        println("\n→ Shutting down...")
        noteWatcher.stop()
        ProcessUtil.deletePid()
        println("→ Goodbye!")
    })

    // 启动 Ktor 服务器
    println("→ Starting server on http://localhost:${config.port}")
    embeddedServer(Netty, port = config.port, host = "0.0.0.0") {
        httpServer(config, noteService, noteWatcher)
    }.start(wait = true)
}
