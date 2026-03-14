package com.peng.markdownviewer.markdown

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Spanned
import android.text.style.LineBackgroundSpan
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.MarkwonSpansFactory
import io.noties.markwon.core.MarkwonTheme
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Node

class CodeBlockPlugin(
    private val context: Context,
    private val isDarkTheme: Boolean
) : AbstractMarkwonPlugin() {

    private val bgColor = if (isDarkTheme) 0xFF1E1E2E.toInt() else 0xFFF5F5F5.toInt()
    private val borderColor = if (isDarkTheme) 0xFF313244.toInt() else 0xFFE0E0E0.toInt()
    private val cornerRadius = 12f
    private val density = context.resources.displayMetrics.density
    private val scaledDensity = context.resources.displayMetrics.scaledDensity

    private fun prependLineNumbers(code: String?): String? {
        if (code.isNullOrEmpty()) return code
        val hasTrailingNewline = code.endsWith("\n")
        val lines = if (hasTrailingNewline) code.dropLast(1).split("\n") else code.split("\n")
        if (lines.isEmpty()) return code
        val width = maxOf(2, lines.size.toString().length)
        val result = lines.mapIndexed { index, line ->
            "%${width}d │ %s".format(index + 1, line)
        }.joinToString("\n")
        return if (hasTrailingNewline) "$result\n" else result
    }

    override fun beforeRender(node: Node) {
        node.accept(object : AbstractVisitor() {
            override fun visit(fencedCodeBlock: FencedCodeBlock) {
                fencedCodeBlock.literal = prependLineNumbers(fencedCodeBlock.literal)
            }
            override fun visit(indentedCodeBlock: IndentedCodeBlock) {
                indentedCodeBlock.literal = prependLineNumbers(indentedCodeBlock.literal)
            }
        })
    }

    override fun configureTheme(builder: MarkwonTheme.Builder) {
        builder
            .codeBlockTypeface(Typeface.MONOSPACE)
            .codeTypeface(Typeface.MONOSPACE)
            .codeBlockTextSize((14 * scaledDensity).toInt())
            .codeTextSize((14 * scaledDensity).toInt())
            .codeBlockMargin((8 * density).toInt())
    }

    override fun configureSpansFactory(builder: MarkwonSpansFactory.Builder) {
        builder.setFactory(FencedCodeBlock::class.java) { _, _ ->
            arrayOf(
                CodeBlockWithLineNumbersSpan(bgColor, borderColor, cornerRadius, density)
            )
        }
        builder.setFactory(IndentedCodeBlock::class.java) { _, _ ->
            arrayOf(
                CodeBlockWithLineNumbersSpan(bgColor, borderColor, cornerRadius, density)
            )
        }
    }
}

class CodeBlockWithLineNumbersSpan(
    private val bgColor: Int,
    private val borderColor: Int,
    private val cornerRadius: Float,
    private val density: Float
) : LineBackgroundSpan {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = borderColor
    }

    override fun drawBackground(
        canvas: Canvas,
        paint: Paint,
        left: Int,
        right: Int,
        top: Int,
        baseline: Int,
        bottom: Int,
        text: CharSequence,
        start: Int,
        end: Int,
        lineNumber: Int
    ) {
        val spanned = text as? Spanned ?: return
        val spanStart = spanned.getSpanStart(this)
        val spanEnd = spanned.getSpanEnd(this)

        val isFirst = start <= spanStart
        val isLast = end >= spanEnd

        // --- Draw background ---
        val pad = 12f * density
        val rect = RectF(
            0f - pad,
            top.toFloat() - if (isFirst) pad else 0f,
            right.toFloat() + pad,
            bottom.toFloat() + if (isLast) pad else 0f
        )

        bgPaint.apply {
            color = bgColor
            style = Paint.Style.FILL
        }

        when {
            isFirst && isLast -> {
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
            }
            isFirst -> {
                val r = RectF(rect.left, rect.top, rect.right, rect.bottom + cornerRadius)
                canvas.drawRoundRect(r, cornerRadius, cornerRadius, bgPaint)
                canvas.drawRoundRect(r, cornerRadius, cornerRadius, borderPaint)
            }
            isLast -> {
                val r = RectF(rect.left, rect.top - cornerRadius, rect.right, rect.bottom)
                canvas.drawRoundRect(r, cornerRadius, cornerRadius, bgPaint)
                canvas.drawRoundRect(r, cornerRadius, cornerRadius, borderPaint)
            }
            else -> {
                canvas.drawRect(rect, bgPaint)
                canvas.drawLine(rect.left, rect.top, rect.left, rect.bottom, borderPaint)
                canvas.drawLine(rect.right, rect.top, rect.right, rect.bottom, borderPaint)
            }
        }
    }
}

fun createCopyOverlay(context: Context, textView: TextView): View {
    val density = context.resources.displayMetrics.density
    val iconSize = (24 * density).toInt()
    val padding = (8 * density).toInt()

    return ImageView(context).apply {
        setImageResource(android.R.drawable.ic_menu_save)
        setPadding(padding, padding, padding, padding)
        layoutParams = FrameLayout.LayoutParams(
            iconSize + padding * 2,
            iconSize + padding * 2
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            topMargin = (4 * density).toInt()
            marginEnd = (4 * density).toInt()
        }
        alpha = 0.6f
        setOnClickListener {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("code", textView.text.toString())
            clipboard.setPrimaryClip(clip)
            Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
        }
    }
}
