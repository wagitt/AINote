package com.localnotes.server

import com.localnotes.model.ErrorResponse
import com.localnotes.model.HealthResponse
import com.localnotes.service.NoteService
import com.localnotes.service.SortField
import com.localnotes.service.SortOrder
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.apiRoutes(noteService: NoteService) {
    route("/api") {

        // 健康检查
        get("/health") {
            call.respond(
                HttpStatusCode.OK,
                HealthResponse(
                    status = "ok",
                    uptime = System.currentTimeMillis() - startTime,
                    noteCount = noteService.getNoteCount()
                )
            )
        }

        // 获取笔记列表
        get("/notes") {
            val sortParam = call.request.queryParameters["sort"] ?: "modified"
            val orderParam = call.request.queryParameters["order"] ?: "desc"
            val tagParam = call.request.queryParameters["tag"]

            val sort = try {
                SortField.valueOf(sortParam.uppercase())
            } catch (e: Exception) {
                SortField.MODIFIED
            }

            val order = try {
                SortOrder.valueOf(orderParam.uppercase())
            } catch (e: Exception) {
                SortOrder.DESC
            }

            val notes = noteService.listNotes(sort, order, tagParam)
            call.respond(HttpStatusCode.OK, notes)
        }

        // 获取笔记详情
        get("/notes/{id}") {
            val id = call.parameters["id"] ?: ""
            val note = noteService.getNote(id)
            if (note != null) {
                call.respond(HttpStatusCode.OK, note)
            } else {
                call.respond(HttpStatusCode.NotFound, ErrorResponse("Note not found: $id"))
            }
        }

        // 获取原始 Markdown
        get("/notes/{id}/raw") {
            val id = call.parameters["id"] ?: ""
            val raw = noteService.getNoteRaw(id)
            if (raw != null) {
                call.respondText(raw, ContentType.parse("text/markdown; charset=UTF-8"))
            } else {
                call.respond(HttpStatusCode.NotFound, ErrorResponse("Note not found: $id"))
            }
        }

        // 删除笔记
        delete("/notes/{id}") {
            val id = call.parameters["id"] ?: ""
            if (noteService.deleteNote(id)) {
                call.respond(HttpStatusCode.NoContent)
            } else {
                call.respond(HttpStatusCode.NotFound, ErrorResponse("Note not found: $id"))
            }
        }

        // 获取所有标签
        get("/tags") {
            val tags = noteService.getAllTags()
            call.respond(HttpStatusCode.OK, tags)
        }
    }
}

// 记录服务启动时间
val startTime = System.currentTimeMillis()
