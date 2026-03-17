package com.peng.markdownviewer.ui.component

import android.text.method.LinkMovementMethod
import android.util.TypedValue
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
import com.peng.markdownviewer.markdown.MarkwonProvider
import com.peng.markdownviewer.viewmodel.ThemeViewModel
import io.noties.markwon.recycler.MarkwonAdapter
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.IndentedCodeBlock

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
            RecyclerView(ctx).apply {
                layoutManager = LinearLayoutManager(ctx)
                this.adapter = adapter
                isNestedScrollingEnabled = true
                onViewCreated?.invoke(this)
            }
        },
        update = { recyclerView ->
            // Update text styles on all visible default text items
            for (i in 0 until recyclerView.childCount) {
                val child = recyclerView.getChildAt(i)
                val textView = child?.findViewById<TextView>(R.id.text)
                if (textView != null) {
                    textView.setTextColor(textColor)
                    textView.setLinkTextColor(linkColor)
                    textView.movementMethod = LinkMovementMethod.getInstance()
                    textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSize.markdownSp)
                }
            }

            // Set markdown content
            adapter.setMarkdown(markwon, markdown)
            adapter.notifyDataSetChanged()
        },
        modifier = modifier.fillMaxSize()
    )
}
