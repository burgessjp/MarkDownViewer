package com.peng.markdownviewer.ui.util

/**
 * 在文本中查找所有不区分大小写的匹配，返回起始偏移列表。
 * 纯函数，便于单测。
 */
fun findMatches(text: String, query: String): List<Int> {
    if (query.isBlank()) return emptyList()
    val matches = mutableListOf<Int>()
    var index = text.indexOf(query, startIndex = 0, ignoreCase = true)
    while (index >= 0) {
        matches.add(index)
        index = text.indexOf(query, startIndex = index + query.length, ignoreCase = true)
    }
    return matches
}
