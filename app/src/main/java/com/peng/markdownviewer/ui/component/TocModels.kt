package com.peng.markdownviewer.ui.component

data class TocHeading(
    val level: Int,
    val title: String,
    val index: Int,
    val sourceOffset: Int,
)

private val headingRegex = Regex("^(#{1,6})\\s+(.+)$")
private val fenceOpenRegex = Regex("^\\s*(`{3,}|~{3,})")

fun extractHeadings(markdown: String): List<TocHeading> {
    val headings = mutableListOf<TocHeading>()
    var inCodeBlock = false
    var fenceChar = ' '
    var fenceLen = 0
    var charOffset = 0

    for (line in markdown.lines()) {
        val trimmed = line.trimStart()
        if (!inCodeBlock) {
            val fenceMatch = fenceOpenRegex.find(trimmed)
            if (fenceMatch != null) {
                inCodeBlock = true
                fenceChar = fenceMatch.groupValues[1][0]
                fenceLen = fenceMatch.groupValues[1].length
            } else {
                val headingMatch = headingRegex.find(line)
                if (headingMatch != null) {
                    headings.add(
                        TocHeading(
                            level = headingMatch.groupValues[1].length,
                            title = stripInlineMarkup(headingMatch.groupValues[2].trim()),
                            index = headings.size,
                            sourceOffset = charOffset,
                        )
                    )
                }
            }
        } else {
            if (trimmed.length >= fenceLen
                && trimmed.all { it == fenceChar || it.isWhitespace() }
                && trimmed.count { it == fenceChar } >= fenceLen
            ) {
                inCodeBlock = false
            }
        }
        charOffset += line.length + 1
    }
    return headings
}

fun stripInlineMarkup(text: String): String {
    var result = text
    // Images must come before links (![alt](url) before [text](url))
    result = result.replace(Regex("!\\[([^]]*)]\\([^)]+\\)"), "$1")
    result = result.replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
    result = result.replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
    result = result.replace(Regex("__(.+?)__"), "$1")
    result = result.replace(Regex("\\*(.+?)\\*"), "$1")
    result = result.replace(Regex("_(.+?)_"), "$1")
    result = result.replace(Regex("`(.+?)`"), "$1")
    result = result.replace(Regex("~~(.+?)~~"), "$1")
    return result.trim()
}
