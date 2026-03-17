package com.peng.markdownviewer.markdown

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.peng.markdownviewer.R
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.recycler.MarkwonAdapter
import io.noties.prism4j.Prism4j
import io.noties.markwon.syntax.Prism4jSyntaxHighlight
import io.noties.markwon.syntax.Prism4jTheme
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Node

class CodeBlockPlugin(
    private val context: Context,
    private val isDarkTheme: Boolean
) : AbstractMarkwonPlugin() {

    private val density = context.resources.displayMetrics.density
    private val scaledDensity = context.resources.displayMetrics.scaledDensity

    override fun configureTheme(builder: MarkwonTheme.Builder) {
        builder
            .codeBlockTypeface(Typeface.MONOSPACE)
            .codeTypeface(Typeface.MONOSPACE)
            .codeBlockTextSize((14 * scaledDensity).toInt())
            .codeTextSize((14 * scaledDensity).toInt())
            .codeBlockMargin((8 * density).toInt())
    }
}

class CodeBlockEntry(
    private val isDarkTheme: Boolean,
    private val prism4j: Prism4j,
    private val prism4jTheme: Prism4jTheme
) : MarkwonAdapter.Entry<Node, CodeBlockEntry.Holder>() {

    private val bgColor = if (isDarkTheme) 0xFF1E1E2E.toInt() else 0xFFF5F5F5.toInt()
    private val borderColor = if (isDarkTheme) 0xFF313244.toInt() else 0xFFE0E0E0.toInt()
    private val lineNumBgColor = if (isDarkTheme) 0xFF181825.toInt() else 0xFFEBEBEB.toInt()
    private val lineNumTextColor = if (isDarkTheme) 0xFF6C7086.toInt() else 0xFF999999.toInt()
    private val dividerColor = if (isDarkTheme) 0xFF313244.toInt() else 0xFFDDDDDD.toInt()
    private val codeTextColor = if (isDarkTheme) 0xFFCDD6F4.toInt() else 0xFF1A1A1A.toInt()
    private val cornerRadius = 12f

    private val highlighter = Prism4jSyntaxHighlight.create(prism4j, prism4jTheme)

    class Holder(itemView: View) : MarkwonAdapter.Holder(itemView) {
        val container: FrameLayout = itemView.findViewById(R.id.code_block_container)
        val lineNumbers: TextView = itemView.findViewById(R.id.line_numbers)
        val divider: View = itemView.findViewById(R.id.divider)
        val codeScroll: HorizontalScrollView = itemView.findViewById(R.id.code_scroll)
        val codeContent: TextView = itemView.findViewById(R.id.code_content)
        val copyButton: ImageView = itemView.findViewById(R.id.copy_button)
    }

    override fun createHolder(inflater: LayoutInflater, parent: ViewGroup): Holder {
        val view = inflater.inflate(R.layout.item_code_block, parent, false)
        return Holder(view)
    }

    override fun bindHolder(markwon: Markwon, holder: Holder, node: Node) {
        val code = when (node) {
            is FencedCodeBlock -> node.literal?.trimEnd('\n') ?: ""
            is IndentedCodeBlock -> node.literal?.trimEnd('\n') ?: ""
            else -> ""
        }
        val language = if (node is FencedCodeBlock) node.info?.takeIf { it.isNotBlank() } else null

        val lines = code.split("\n")
        val density = holder.itemView.context.resources.displayMetrics.density

        // --- Container background ---
        val bgDrawable = GradientDrawable().apply {
            setColor(bgColor)
            setStroke((1 * density).toInt(), borderColor)
            this.cornerRadius = this@CodeBlockEntry.cornerRadius * density
        }
        holder.container.background = bgDrawable
        holder.container.clipToOutline = true

        // --- Line numbers ---
        val lineNumWidth = maxOf(2, lines.size.toString().length)
        val lineNumbersText = lines.indices.joinToString("\n") { i ->
            "%${lineNumWidth}d".format(i + 1)
        }
        holder.lineNumbers.text = lineNumbersText
        holder.lineNumbers.setTextColor(lineNumTextColor)
        holder.lineNumbers.setBackgroundColor(lineNumBgColor)

        // --- Divider ---
        holder.divider.setBackgroundColor(dividerColor)

        // --- Code content with syntax highlighting ---
        val highlighted = if (language != null) {
            highlighter.highlight(language, code)
        } else {
            code
        }
        holder.codeContent.text = highlighted
        holder.codeContent.setTextColor(codeTextColor)

        // Reset scroll position
        holder.codeScroll.scrollTo(0, 0)

        // --- Copy button ---
        holder.copyButton.setOnClickListener {
            val clipboard = holder.itemView.context.getSystemService(Context.CLIPBOARD_SERVICE)
                as ClipboardManager
            val clip = ClipData.newPlainText("code", code)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(holder.itemView.context, "已复制", Toast.LENGTH_SHORT).show()
        }
    }
}
