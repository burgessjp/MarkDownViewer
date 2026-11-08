package com.peng.markdownviewer.ui.screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.mikepenz.aboutlibraries.ui.compose.ChipColors
import com.mikepenz.aboutlibraries.ui.compose.LibraryColors
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.peng.markdownviewer.R
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.theme.brandTitle

/**
 * 开源许可页：列出本项目所有运行时依赖的库及其 License 全文。
 *
 * 数据由 AboutLibraries Gradle 插件在编译期自动收集（`R.raw.aboutlibraries`），
 * 新增依赖会自动出现，无需手工维护。组件默认 badge 色为 Google 蓝，
 * 此处统一为设计系统的中性灰 chip（色彩职责：界面 = 墨，docs/design-system.md）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(
    onNavigateBack: () -> Unit = {},
) {
    val librariesState = produceLibraries(R.raw.aboutlibraries)
    val libraries by librariesState

    val chipBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val chipFg = MaterialTheme.colorScheme.onSurfaceVariant
    val neutralColors = object : LibraryColors {
        override val libraryBackgroundColor = MaterialTheme.colorScheme.background
        override val libraryContentColor = MaterialTheme.colorScheme.onSurface
        override val versionChipColors = object : ChipColors {
            override val containerColor = chipBg
            override val contentColor = chipFg
        }
        override val licenseChipColors = object : ChipColors {
            override val containerColor = chipBg
            override val contentColor = chipFg
        }
        override val fundingChipColors = object : ChipColors {
            override val containerColor = chipBg
            override val contentColor = chipFg
        }
        override val dialogBackgroundColor = MaterialTheme.colorScheme.surfaceContainerLowest
        override val dialogContentColor = MaterialTheme.colorScheme.onSurface
        override val dialogConfirmButtonColor = MaterialTheme.colorScheme.primary
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("开源许可", style = MaterialTheme.typography.brandTitle()) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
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
                colors = neutralColors,
            )
        }
    }
}
