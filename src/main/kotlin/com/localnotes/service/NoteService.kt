package com.localnotes.service

import com.localnotes.model.Note
import com.localnotes.model.NoteListItem
import com.localnotes.model.TagCount
import com.localnotes.util.MarkdownUtil
import kotlinx.serialization.ExperimentalSerializationApi
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicReference

class NoteService(private val notesDir: Path) {

    private val cache = AtomicReference<List<NoteListItem>>(emptyList())
    private val contentCache = ConcurrentHashMap<String, Note>()

    init {
        notesDir.toFile().mkdirs()
        refreshCache()
    }

    /**
     * 获取笔记列表
     */
    fun listNotes(
        sortField: SortField = SortField.MODIFIED,
        sortOrder: SortOrder = SortOrder.DESC,
        tag: String? = null
    ): List<NoteListItem> {
        var list = cache.get()

        if (!tag.isNullOrBlank()) {
            list = list.filter { note -> note.tags.any { it.equals(tag, ignoreCase = true) } }
        }

        return when (sortField) {
            SortField.MODIFIED -> if (sortOrder == SortOrder.DESC) list.sortedByDescending { it.modified } else list.sortedBy { it.modified }
            SortField.TITLE -> if (sortOrder == SortOrder.DESC) list.sortedByDescending { it.title } else list.sortedBy { it.title }
        }
    }

    /**
     * 获取一篇完整笔记
     */
    fun getNote(id: String): Note? {
        // Check cache first
        contentCache[id]?.let { return it }

        val file = findNoteFile(id) ?: return null
        return readNoteFile(file)
    }

    /**
     * 获取笔记原始 Markdown 内容
     */
    fun getNoteRaw(id: String): String? {
        val file = findNoteFile(id) ?: return null
        return try {
            file.readText(Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 删除笔记
     */
    fun deleteNote(id: String): Boolean {
        val file = findNoteFile(id) ?: return false
        val deleted = file.delete()
        if (deleted) {
            contentCache.remove(id)
            refreshCache()
        }
        return deleted
    }

    /**
     * 获取所有标签及计数
     */
    fun getAllTags(): List<TagCount> {
        val tagCounts = mutableMapOf<String, Int>()
        for (note in cache.get()) {
            for (tag in note.tags) {
                tagCounts[tag] = (tagCounts[tag] ?: 0) + 1
            }
        }
        return tagCounts.entries
            .map { TagCount(it.key, it.value) }
            .sortedByDescending { it.count }
    }

    fun getNoteCount(): Int = cache.get().size

    /**
     * 刷新缓存：扫描 notes 目录
     */
    fun refreshCache() {
        val notesDirFile = notesDir.toFile()
        if (!notesDirFile.exists() || !notesDirFile.isDirectory) {
            cache.set(emptyList())
            return
        }

        val mdFiles = notesDirFile.listFiles { file ->
            file.isFile && file.name.endsWith(".md")
        } ?: emptyArray()

        val items = mdFiles.mapNotNull { file ->
            try {
                buildListItem(file)
            } catch (e: Exception) {
                println("Warning: failed to parse ${file.name}: ${e.message}")
                null
            }
        }

        cache.set(items)

        // Clean up content cache for deleted files
        val existingIds = items.map { it.id }.toSet()
        val keysToRemove = contentCache.keys().filter { it !in existingIds }
        keysToRemove.forEach { contentCache.remove(it) }
    }

    private fun findNoteFile(id: String): File? {
        val file = notesDir.resolve("$id.md").toFile()
        return if (file.exists()) file else null
    }

    private fun readNoteFile(file: File): Note {
        val id = file.nameWithoutExtension
        val content = try {
            file.readText(Charsets.UTF_8)
        } catch (e: Exception) {
            file.readBytes().toString(Charsets.UTF_8)
        }

        val attrs = Files.readAttributes(file.toPath(), BasicFileAttributes::class.java)
        val modified = formatTimestamp(attrs.lastModifiedTime().toInstant())

        val note = Note(
            id = id,
            title = MarkdownUtil.extractTitle(content),
            content = content,
            modified = modified,
            tags = MarkdownUtil.extractTags(content),
            wordCount = MarkdownUtil.countWords(content)
        )

        // Cache the full note
        contentCache[id] = note
        return note
    }

    @OptIn(ExperimentalSerializationApi::class)
    private fun buildListItem(file: File): NoteListItem {
        val id = file.nameWithoutExtension
        val content = try {
            file.readText(Charsets.UTF_8)
        } catch (e: Exception) {
            file.readBytes().toString(Charsets.UTF_8)
        }

        val attrs = Files.readAttributes(file.toPath(), BasicFileAttributes::class.java)
        val modified = formatTimestamp(attrs.lastModifiedTime().toInstant())

        return NoteListItem(
            id = id,
            title = MarkdownUtil.extractTitle(content),
            modified = modified,
            excerpt = MarkdownUtil.extractExcerpt(content),
            tags = MarkdownUtil.extractTags(content),
            wordCount = MarkdownUtil.countWords(content)
        )
    }

    private fun formatTimestamp(instant: Instant): String {
        val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
            .withZone(ZoneId.systemDefault())
        return formatter.format(instant).take(19) // "2024-07-03T14:30:00"
    }
}

enum class SortField { MODIFIED, TITLE }
enum class SortOrder { ASC, DESC }

// Simple concurrent hash map for content cache
private class ConcurrentHashMap<K, V> {
    private val map = mutableMapOf<K, V>()

    @Synchronized
    operator fun get(key: K): V? = map[key]

    @Synchronized
    operator fun set(key: K, value: V) {
        map[key] = value
    }

    @Synchronized
    fun remove(key: K): V? = map.remove(key)

    @Synchronized
    fun keys(): Set<K> = map.keys.toSet()
}
