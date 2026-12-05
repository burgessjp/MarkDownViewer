package com.peng.markdownviewer.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.ui.icon.AppIcons

/** 文首 YAML Frontmatter 键值对。 */
data class FrontmatterData(
    val entries: List<Pair<String, String>>,
)

/** 剥离 Frontmatter 后的文档拆分结果。 */
data class ParsedMarkdown(
    val frontmatter: FrontmatterData?,
    val body: String,
)

/** GitHub Alerts / Callout 语义类型。 */
enum class CalloutType(val defaultLabel: String) {
    NOTE("注意"),
    TIP("提示"),
    IMPORTANT("重要"),
    WARNING("警告"),
    CAUTION("谨慎"),
}

data class CalloutData(
    val type: CalloutType,
    val title: String,
    val body: String,
)

private val FRONTMATTER_KEY_REGEX = Regex("""^([A-Za-z0-9_\-\u4e00-\u9fff]+)\s*:\s*(.*)$""")
private val CALLOUT_HEADER_REGEX = Regex(
    """^\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)\](?:[ \t]+(.+))?$""",
    RegexOption.IGNORE_CASE,
)

/**
 * 提取文首 YAML Frontmatter（`--- ... ---`）。
 * 仅当文首以独立 `---` 开闭且内部至少含一条 `key: value` 时生效，避免误伤普通分割线。
 */
fun parseFrontmatter(markdown: String): ParsedMarkdown {
    val clean = markdown.removePrefix("\uFEFF")
    val lines = clean.lines()
    if (lines.size < 3 || lines.first().trim() != "---") {
        return ParsedMarkdown(null, markdown)
    }
    var closeIndex = -1
    for (i in 1 until lines.size) {
        val trimmed = lines[i].trim()
        if (trimmed == "---" || trimmed == "...") {
            closeIndex = i
            break
        }
    }
    if (closeIndex <= 1) return ParsedMarkdown(null, markdown)

    val entries = mutableListOf<Pair<String, String>>()
    var currentKey: String? = null
    val listValues = mutableListOf<String>()

    fun flushListValue() {
        val key = currentKey
        if (key != null && listValues.isNotEmpty()) {
            entries.add(key to listValues.joinToString(", "))
            listValues.clear()
            currentKey = null
        }
    }

    for (i in 1 until closeIndex) {
        val rawLine = lines[i]
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("#")) continue

        if (trimmed.startsWith("- ") && currentKey != null) {
            listValues.add(unquoteYaml(trimmed.removePrefix("- ").trim()))
            continue
        }

        val match = FRONTMATTER_KEY_REGEX.matchEntire(trimmed)
        if (match != null) {
            flushListValue()
            val key = match.groupValues[1].trim()
            val value = unquoteYaml(match.groupValues[2].trim())
            if (value.isEmpty()) {
                currentKey = key
            } else {
                entries.add(key to value)
                currentKey = null
            }
        }
    }
    flushListValue()

    if (entries.isEmpty()) return ParsedMarkdown(null, markdown)

    val body = lines.drop(closeIndex + 1)
        .dropWhile { it.isBlank() }
        .joinToString("\n")
    return ParsedMarkdown(FrontmatterData(entries), body)
}

private fun unquoteYaml(raw: String): String {
    if (raw.length >= 2) {
        if ((raw.startsWith('"') && raw.endsWith('"')) || (raw.startsWith('\'') && raw.endsWith('\''))) {
            return raw.substring(1, raw.length - 1)
        }
    }
    return raw
}

/**
 * 解析引用块文本是否为 GitHub Alert / Callout（如 `> [!NOTE]\n> 正文`）。
 * 传入节点源码（含每行前缀 `>`）或去前缀后的文本均可。
 */
fun parseCallout(rawBlockQuote: String): CalloutData? {
    val lines = rawBlockQuote.lines().map { line ->
        line.trimStart().removePrefix(">").removePrefix(" ")
    }
    val firstNonBlankIndex = lines.indexOfFirst { it.isNotBlank() }
    if (firstNonBlankIndex < 0) return null

    val headerMatch = CALLOUT_HEADER_REGEX.matchEntire(lines[firstNonBlankIndex].trim())
        ?: return null
    val type = runCatching {
        CalloutType.valueOf(headerMatch.groupValues[1].uppercase())
    }.getOrNull() ?: return null

    val customTitle = headerMatch.groupValues[2].trim()
    val title = customTitle.ifEmpty { type.defaultLabel }
    val body = lines.drop(firstNonBlankIndex + 1)
        .dropWhile { it.isBlank() }
        .dropLastWhile { it.isBlank() }
        .joinToString("\n")
    return CalloutData(type = type, title = title, body = body)
}

/** Callout 语义色（适配浅/深色背景）。 */
@Composable
internal fun calloutAccentColor(type: CalloutType): Color = when (type) {
    CalloutType.NOTE -> Color(0xFF2F81F7)
    CalloutType.TIP -> Color(0xFF2DA44E)
    CalloutType.IMPORTANT -> Color(0xFF8957E5)
    CalloutType.WARNING -> Color(0xFFD29922)
    CalloutType.CAUTION -> Color(0xFFDA3633)
}

/** 文首 Frontmatter 轻量折叠卡片（不喧宾夺主，默认收起摘要）。 */
@Composable
fun FrontmatterCard(
    frontmatter: FrontmatterData,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(frontmatter) { mutableStateOf(false) }
    val summary = remember(frontmatter) {
        frontmatter.entries.take(2).joinToString(" · ") { "${it.first}: ${it.second}" }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "文档属性 (${frontmatter.entries.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!expanded && summary.isNotBlank()) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (expanded) AppIcons.CaretUp else AppIcons.CaretDown,
                    contentDescription = if (expanded) "收起属性" else "展开属性",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    frontmatter.entries.forEach { (key, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = key,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(88.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 原生模式 Callout 提示框。 */
@Composable
internal fun CalloutBlock(
    callout: CalloutData,
    modifier: Modifier = Modifier,
) {
    val accent = calloutAccentColor(callout.type)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.08f))
            .height(IntrinsicSize.Min)
            .padding(end = 12.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .fillMaxHeight()
                .background(accent, RoundedCornerShape(2.dp)),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = callout.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = accent,
            )
            if (callout.body.isNotBlank()) {
                Text(
                    text = callout.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
