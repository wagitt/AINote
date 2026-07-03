package com.localnotes.util

/**
 * Markdown 文件元数据提取工具
 */
object MarkdownUtil {

    /**
     * 从 Markdown 文本中提取标题（第一个 H1）
     */
    fun extractTitle(content: String): String {
        val lines = content.lines()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("# ") && !trimmed.startsWith("## ")) {
                return trimmed.removePrefix("# ").trim()
            }
        }
        // Fallback: use first non-empty line
        return lines.firstOrNull { it.isNotBlank() }?.trim()?.take(60) ?: "Untitled"
    }

    /**
     * 提取摘要（blockquote 或第一段正文）
     */
    fun extractExcerpt(content: String): String {
        val lines = content.lines()
        // Try to find a blockquote first
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("> ")) {
                return trimmed.removePrefix("> ").trim().take(150)
            }
        }
        // Fallback: find first paragraph after the title
        var foundTitle = false
        var blankAfterTitle = false
        for (line in lines) {
            val trimmed = line.trim()
            if (!foundTitle && trimmed.startsWith("# ") && !trimmed.startsWith("## ")) {
                foundTitle = true
                continue
            }
            if (foundTitle) {
                // Skip metadata lines (tags, date)
                if (trimmed.startsWith("**Tags:") || trimmed.startsWith("**Date:")) continue
                if (trimmed.isBlank()) {
                    blankAfterTitle = true
                    continue
                }
                if (blankAfterTitle && trimmed.isNotBlank() && !trimmed.startsWith("#")) {
                    return trimmed.take(150)
                }
                if (!blankAfterTitle && trimmed.isNotBlank() && !trimmed.startsWith("#")) {
                    return trimmed.take(150)
                }
            }
        }
        return ""
    }

    /**
     * 从 **Tags:** 行提取标签
     */
    fun extractTags(content: String): List<String> {
        val tagLine = content.lines().firstOrNull { line ->
            line.trim().startsWith("**Tags:") || line.trim().startsWith("**tags:")
        } ?: return emptyList()

        val tagsPart = tagLine
            .replace(Regex("""\*\*[Tt]ags:\*\*"""), "")
            .trim()

        return tagsPart
            .split(",", "，")
            .map { it.trim().trim('#') }
            .filter { it.isNotBlank() }
    }

    /**
     * 统计字数（中英文混合）
     */
    fun countWords(content: String): Int {
        // Simple approach: count non-whitespace characters for CJK, plus word count for ASCII
        val cjkCount = content.count { it.code > 127 }
        val asciiWords = content.split(Regex("\\s+")).count { it.any { c -> c.code <= 127 } }
        return cjkCount + asciiWords
    }
}
