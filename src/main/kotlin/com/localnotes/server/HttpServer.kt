package com.localnotes.server

import com.localnotes.config.AppConfig
import com.localnotes.service.NoteService
import com.localnotes.service.NoteWatcher
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.Json

fun Application.httpServer(
    config: AppConfig,
    noteService: NoteService,
    noteWatcher: NoteWatcher
) {
    // JSON 序列化配置
    install(ContentNegotiation) {
        json(Json {
            prettyPrint = false
            isLenient = true
            ignoreUnknownKeys = true
        })
    }

    // 错误处理
    install(StatusPages) {
        exception<Throwable> { call, cause ->
            call.respond(
                HttpStatusCode.InternalServerError,
                mapOf("error" to (cause.message ?: "Unknown error"))
            )
        }
    }

    // 路由
    routing {
        // API 路由
        apiRoutes(noteService)

        // 静态文件服务（前端）
        staticResources("/", "static")
    }
}
