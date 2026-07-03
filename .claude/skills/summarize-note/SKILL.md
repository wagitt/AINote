---
name: summarize-note
description: >
  当用户请求"总结对话"、"保存笔记"、"记录下来"、"整理成笔记"、
  "summarize"、"save as note"、"归档"时触发。
  将当前对话整理为结构化 Markdown，存入本地笔记服务。
keywords:
  - 总结
  - 笔记
  - 保存
  - 记录
  - 整理
  - 归档
  - summarize
  - note
  - save
  - markdown
---

# Summarize Note Skill

## 触发条件

当用户使用以下类似表达时自动调用本 Skill：
- "帮我把上面的问答总结成笔记"
- "整理一下保存到笔记"
- "记录下来"
- "保存到本地笔记"
- "summarize this conversation"
- "make a note"

## 笔记格式

每篇笔记必须严格遵循以下结构：

```markdown
# 清晰描述性的标题（H1）

> 一句话概括这篇笔记的核心内容（用作列表页预览）

**Tags:** 标签1, 标签2, 标签3
**Date:** YYYY-MM-DD

## 正文第一级标题

正文内容...

### 子标题

更多内容...

- 使用列表整理要点
- 保持清晰

```语言
// 代码块必须标注语言以支持语法高亮
```

## 关键要点

- ...
```

### 格式规则

1. **第一行必须是 H1 标题**（`# 标题`），作为列表页的显示标题
2. **紧接着是 blockquote 摘要**（`> 摘要`），作为列表页的预览文字
3. **Tags 行**：`**Tags:** tag1, tag2, tag3`（英文逗号分隔，不含 # 前缀）
4. **Date 行**：`**Date:** YYYY-MM-DD`
5. **代码块必须标注语言**：```kotlin、```bash、```python 等，确保语法高亮
6. **内容结构化**：使用 H2/H3 构建清晰的层级

## 命名规范

文件名格式：`YYYY-MM-DD-slugified-title.md`

规则：
- 日期前缀（ISO 格式，确保按文件名排序即可按时间排序）
- 标题部分用 `-` 分隔
- 只保留字母、数字、中文、连字符
- 去掉特殊字符（`#`, `?`, `!`, `:`, `/` 等）

**正确示例：**
- `2024-07-03-kotlin-ktor-note-service.md`
- `2024-07-03-agent-skills-mcp-概念总结.md`
- `2024-07-02-导航3迁移实践.md`

**错误示例：**
- `Kotlin学习笔记.md`（缺少日期前缀）
- `2024/07/03-笔记.md`（日期格式错误）
- `2024-07-03-Note#1.md`（包含特殊字符）

## 存储位置

默认目录：`~/.local-notes/notes/`

可通过环境变量 `LOCAL_NOTES_DIR` 覆盖。

## 服务生命周期（懒启动）

在写入笔记文件之前，确认本地笔记服务是否已运行：

### Windows:
```bash
curl -s http://localhost:8088/api/health >nul 2>&1 || start /B javaw -jar "%USERPROFILE%\.local-notes\local-notes.jar"
```

### Linux / macOS:
```bash
curl -s http://localhost:8088/api/health >/dev/null 2>&1 || java -jar ~/.local-notes/local-notes.jar &
```

**启动后等待策略：**
- 轮询 `http://localhost:8088/api/health`
- 每次间隔 300ms，最多尝试 10 次（共 3 秒）
- 收到 200 OK 后继续
- 如果 3 秒后仍未就绪，告知用户手动启动服务

**备选方案（推荐）：**
- 如果不想等待服务启动，也可以直接写文件到 `~/.local-notes/notes/`
- 笔记文件本身不会丢失，等用户下次打开浏览器时服务自然就加载到了
- 这个方法更简单、更可靠，推荐优先使用

## 内容质量要求

1. **保留关键信息**：对话中的代码片段、架构决策、命名约定等
2. **逻辑清晰**：使用标题构建可扫描的文档结构
3. **适合回顾**：想象一个月后回看这篇笔记，能否快速理解？
4. **链接关联**：如果有相关的其他笔记或外部文档，用链接关联起来
5. **不要过度冗长**：总结的价值在于提炼，不是复制粘贴

## 完成后

告知用户："📝 笔记已保存：[标题] → [文件路径]"，并提醒可以在浏览器打开 `http://localhost:8088` 查看。
