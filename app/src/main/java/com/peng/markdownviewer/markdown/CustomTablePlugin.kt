package com.peng.markdownviewer.markdown

import android.content.Context
import io.noties.markwon.AbstractMarkwonPlugin

class CustomTablePlugin(
    private val context: Context,
    private val isDarkTheme: Boolean
) : AbstractMarkwonPlugin() {
    // Table styling is handled by Markwon's built-in TablePlugin.
    // This plugin is a placeholder for future table customizations.
}
