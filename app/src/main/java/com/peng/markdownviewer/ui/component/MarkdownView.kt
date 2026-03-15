package com.peng.markdownviewer.ui.component

import android.graphics.Typeface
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
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.markdown.MarkwonProvider
import com.peng.markdownviewer.viewmodel.ThemeViewModel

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

    AndroidView(
        factory = { ctx ->
            TextView(ctx).apply {
                typeface = Typeface.SERIF
                setTextIsSelectable(true)
                movementMethod = LinkMovementMethod.getInstance()
                setTextColor(textColor)
                setLinkTextColor(linkColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSize.markdownSp)
                val padding = (16 * ctx.resources.displayMetrics.density).toInt()
                setPadding(padding, padding, padding, padding)
                onViewCreated?.invoke(this)
            }
        },
        update = { textView ->
            textView.setTextColor(textColor)
            textView.setLinkTextColor(linkColor)
            textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSize.markdownSp)
            markwon.setMarkdown(textView, markdown)
        },
        modifier = modifier.fillMaxSize()
    )
}
