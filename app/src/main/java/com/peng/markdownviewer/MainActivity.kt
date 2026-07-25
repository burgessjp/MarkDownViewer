package com.peng.markdownviewer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.peng.markdownviewer.ui.AppNavigation
import com.peng.markdownviewer.ui.theme.AppTheme
import com.peng.markdownviewer.viewmodel.HistoryViewModel
import com.peng.markdownviewer.viewmodel.MarkdownViewModel
import com.peng.markdownviewer.viewmodel.ThemeViewModel

class MainActivity : ComponentActivity() {

    private val themeViewModel: ThemeViewModel by viewModels()
    private val markdownViewModel: MarkdownViewModel by viewModels()
    private val historyViewModel: HistoryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialUri = extractUri(intent)
        Log.d("MarkdownViewer", "onCreate intent=${intent?.action} uri=$initialUri data=${intent?.data} type=${intent?.type}")

        setContent {
            AppTheme(themeViewModel = themeViewModel) {
                AppNavigation(
                    initialUri = initialUri,
                    themeViewModel = themeViewModel,
                    markdownViewModel = markdownViewModel,
                    historyViewModel = historyViewModel
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val uri = extractUri(intent)
        Log.d("MarkdownViewer", "onNewIntent intent=${intent.action} uri=$uri data=${intent.data} type=${intent.type}")
        uri?.let {
            val persisted = try {
                contentResolver.takePersistableUriPermission(
                    it, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            } catch (_: SecurityException) { false }
            markdownViewModel.requestOpen(it, persisted)
        }
    }

    private fun extractUri(intent: Intent?): Uri? {
        if (intent == null) return null

        // 1. Direct data URI (ACTION_VIEW or any action with data)
        intent.data?.let { return it }

        // 2. ACTION_SEND: try EXTRA_STREAM
        if (intent.action == Intent.ACTION_SEND) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)?.let { return it }
        }

        // 3. ClipData fallback (some apps like WeChat put URI in clipData)
        intent.clipData?.let { clipData ->
            if (clipData.itemCount > 0) {
                clipData.getItemAt(0)?.uri?.let { return it }
            }
        }

        return null
    }
}
