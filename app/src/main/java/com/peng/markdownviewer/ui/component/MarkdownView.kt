package com.peng.markdownviewer.ui.component

import android.annotation.SuppressLint
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.peng.markdownviewer.R
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.markdown.CodeBlockEntry
import com.peng.markdownviewer.markdown.MarkdownSpacingDecoration
import com.peng.markdownviewer.markdown.MarkwonProvider
import com.peng.markdownviewer.viewmodel.ThemeViewModel
import io.noties.markwon.MarkwonReducer
import io.noties.markwon.recycler.MarkwonAdapter
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.IndentedCodeBlock

// Tag keys for storing state on the RecyclerView
private val TAG_LAST_MARKDOWN = R.id.text + 1000
private val TAG_TEXT_COLOR = R.id.text + 1001
private val TAG_LINK_COLOR = R.id.text + 1002
private val TAG_FONT_SIZE = R.id.text + 1003
private val TAG_SPACING_DECORATION = R.id.text + 1004
private val TAG_HIGHLIGHT_COLOR = R.id.text + 1005

@SuppressLint("ClickableViewAccessibility")
private fun applyTextStyle(child: View, textColor: Int, linkColor: Int, highlightColor: Int, fontSizeSp: Float) {
    val textView = child.findViewById<TextView>(R.id.text) ?: return
    textView.setTextColor(textColor)
    textView.setLinkTextColor(linkColor)
    textView.highlightColor = highlightColor
    textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
    // Re-enable text selection. This must be called after any movementMethod changes
    // (e.g. by Markwon) to ensure the correct ArrowKeyMovementMethod is set,
    // which supports both text selection and ClickableSpan link handling.
    textView.setTextIsSelectable(true)
    // Only prevent parent from intercepting touch events when the user
    // is actively selecting text (hasSelection), so normal scrolling still works.
    textView.setOnTouchListener { v, event ->
        val tv = v as TextView
        if (tv.hasSelection()) {
            v.parent?.requestDisallowInterceptTouchEvent(true)
            if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
                v.parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        false
    }
}

@Composable
fun MarkdownView(
    markdown: String,
    modifier: Modifier = Modifier,
    themeViewModel: ThemeViewModel = viewModel(),
    onViewCreated: ((View) -> Unit)? = null
) {
    val context = LocalContext.current
    val themeMode by themeViewModel.themeMode.collectAsState()
    val fontSize by themeViewModel.fontSize.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val textColor = MaterialTheme.colorScheme.onBackground.toArgb()
    val linkColor = MaterialTheme.colorScheme.primary.toArgb()
    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f).toArgb()

    val markwonProvider = remember(context) { MarkwonProvider(context) }
    val markwon = remember(isDark) { markwonProvider.get(isDark) }

    val adapter = remember(isDark) {
        val prismTheme = markwonProvider.getPrismTheme(isDark)
        val codeBlockEntry = CodeBlockEntry(isDark, markwonProvider.prism4j, prismTheme)
        MarkwonAdapter.builder(R.layout.item_markdown_text, R.id.text)
            .include(FencedCodeBlock::class.java, codeBlockEntry)
            .include(IndentedCodeBlock::class.java, codeBlockEntry)
            .build()
    }

    AndroidView(
        factory = { ctx ->
            val spacingDecoration = MarkdownSpacingDecoration(ctx)
            RecyclerView(ctx).apply {
                layoutManager = LinearLayoutManager(ctx)
                this.adapter = adapter
                addItemDecoration(spacingDecoration)
                setTag(TAG_SPACING_DECORATION, spacingDecoration)
                isNestedScrollingEnabled = true

                // Attach listener: style items as they come into view
                addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
                    override fun onChildViewAttachedToWindow(child: View) {
                        val rv = child.parent as? RecyclerView ?: return
                        val tc = rv.getTag(TAG_TEXT_COLOR) as? Int ?: return
                        val lc = rv.getTag(TAG_LINK_COLOR) as? Int ?: return
                        val hc = rv.getTag(TAG_HIGHLIGHT_COLOR) as? Int ?: return
                        val fs = rv.getTag(TAG_FONT_SIZE) as? Float ?: return
                        applyTextStyle(child, tc, lc, hc, fs)
                    }
                    override fun onChildViewDetachedFromWindow(child: View) {}
                })

                onViewCreated?.invoke(this)
            }
        },
        update = { recyclerView ->
            // Store current style values as tags so the attach listener can read them
            recyclerView.setTag(TAG_TEXT_COLOR, textColor)
            recyclerView.setTag(TAG_LINK_COLOR, linkColor)
            recyclerView.setTag(TAG_HIGHLIGHT_COLOR, highlightColor)
            recyclerView.setTag(TAG_FONT_SIZE, fontSize.markdownSp)

            // Re-style already-attached children when style settings change
            for (i in 0 until recyclerView.childCount) {
                val child = recyclerView.getChildAt(i)
                if (child != null) {
                    applyTextStyle(child, textColor, linkColor, highlightColor, fontSize.markdownSp)
                }
            }

            // Only reload markdown content when it actually changes
            val lastMarkdown = recyclerView.getTag(TAG_LAST_MARKDOWN) as? String
            if (lastMarkdown != markdown) {
                recyclerView.setTag(TAG_LAST_MARKDOWN, markdown)
                adapter.setMarkdown(markwon, markdown)

                // Parse nodes for spacing decoration (same reducer as MarkwonAdapter default)
                val decoration = recyclerView.getTag(TAG_SPACING_DECORATION) as? MarkdownSpacingDecoration
                if (decoration != null) {
                    val document = markwon.parse(markdown)
                    val nodes = MarkwonReducer.directChildren().reduce(document)
                    decoration.updateNodes(nodes)
                }

                @Suppress("NotifyDataSetChanged")
                adapter.notifyDataSetChanged()
            }
        },
        modifier = modifier.fillMaxSize()
    )
}
