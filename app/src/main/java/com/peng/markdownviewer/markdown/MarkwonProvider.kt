package com.peng.markdownviewer.markdown

import android.content.Context
import io.noties.markwon.Markwon
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.html.HtmlPlugin
import io.noties.markwon.syntax.Prism4jThemeDarkula
import io.noties.markwon.syntax.Prism4jThemeDefault
import io.noties.markwon.syntax.SyntaxHighlightPlugin
import io.noties.markwon.syntax.Prism4jTheme
import io.noties.prism4j.Prism4j

class MarkwonProvider(private val context: Context) {

    val prism4j = Prism4j(GrammarLocatorDef())

    fun getPrismTheme(isDarkTheme: Boolean): Prism4jTheme {
        return if (isDarkTheme) {
            Prism4jThemeDarkula.create()
        } else {
            Prism4jThemeDefault.create()
        }
    }

    fun get(isDarkTheme: Boolean): Markwon {
        val prismTheme = getPrismTheme(isDarkTheme)

        return Markwon.builder(context)
            .usePlugin(StrikethroughPlugin.create())
            .usePlugin(TablePlugin.create(context))
            .usePlugin(HtmlPlugin.create())
            .usePlugin(SyntaxHighlightPlugin.create(prism4j, prismTheme))
            .usePlugin(CodeBlockPlugin(context, isDarkTheme))
            .usePlugin(CustomTablePlugin(context, isDarkTheme))
            .usePlugin(BlockQuotePlugin(context, isDarkTheme))
            .build()
    }
}
