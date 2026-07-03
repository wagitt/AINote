package com.localnotes.model

import kotlinx.serialization.Serializable

/**
 * 笔记列表项（侧边栏用，不含完整正文）
 */
@Serializable
data class NoteListItem(
    val id: String,
    val title: String,
    val modified: String,
    val excerpt: String,
    val tags: List<String>,
    val wordCount: Int
)

/**
 * 完整笔记（含 Markdown 正文）
 */
@Serializable
data class Note(
    val id: String,
    val title: String,
    val content: String,
    val modified: String,
    val tags: List<String>,
    val wordCount: Int
)

/**
 * 标签及对应笔记数量
 */
@Serializable
data class TagCount(
    val name: String,
    val count: Int
)
