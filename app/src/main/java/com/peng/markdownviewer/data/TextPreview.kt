package com.peng.markdownviewer.data

/** 列表摘要：前若干非空行去 Markdown 标记后拼接，约 300 字。 */
fun makePreview(content: String): String {
    return content.lineSequence()
        .map { it.trim().trimStart('#', '>', '-', '*', '+').trim() }
        .filter { it.isNotEmpty() && !it.startsWith("```") }
        .take(4)
        .joinToString(" ")
        .take(300)
}
