package com.peng.markdownviewer.markdown

import android.content.Context
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.core.MarkwonTheme

class BlockQuotePlugin(
    private val context: Context,
    private val isDarkTheme: Boolean
) : AbstractMarkwonPlugin() {

    private val stripeColor = if (isDarkTheme) 0xFF6EC6F5.toInt() else 0xFF2AABEE.toInt()
    private val density = context.resources.displayMetrics.density

    override fun configureTheme(builder: MarkwonTheme.Builder) {
        builder
            .blockQuoteColor(stripeColor)
            .blockQuoteWidth((3 * density).toInt())
            .blockMargin((16 * density).toInt())
    }
}
