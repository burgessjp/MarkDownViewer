package com.peng.markdownviewer.ui.screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.peng.markdownviewer.R
import com.peng.markdownviewer.ui.icon.AppIcons

/**
 * 开源许可页：列出本项目所有运行时依赖的库及其 License 全文。
 *
 * 数据由 AboutLibraries Gradle 插件在编译期自动收集（`R.raw.aboutlibraries`），
 * 新增依赖会自动出现，无需手工维护。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(
    onNavigateBack: () -> Unit = {},
) {
    val librariesState = produceLibraries(R.raw.aboutlibraries)
    val libraries by librariesState

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("开源许可") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = AppIcons.ArrowLeft,
                            contentDescription = "返回",
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        libraries?.let {
            LibrariesContainer(
                libraries = it,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
            )
        }
    }
}
